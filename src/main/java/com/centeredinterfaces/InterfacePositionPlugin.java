/*
 * Copyright (c) 2026, wukuna
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.centeredinterfaces;

import com.google.inject.Provides;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.FocusChanged;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetPositionMode;
import net.runelite.api.widgets.WidgetSizeMode;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.input.MouseManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
    name = "Centered Interfaces",
    configName = InterfacePositionConfig.GROUP,
    description = "Center or Alt-drag supported game windows in resizable mode",
    tags = {"bank", "pin", "slayer", "settings", "skill", "shop", "deposit", "exchange", "collection", "interface", "position", "center", "drag"},
    conflicts = {"Improved Banking", "Flexible Bank"},
    enabledByDefault = true
)
public class InterfacePositionPlugin extends Plugin
{
    @Inject Client client;
    @Inject ClientThread clientThread;
    @Inject InterfacePositionConfig config;
    @Inject ConfigManager configManager;
    @Inject MouseManager mouseManager;

    final InterfacePositionDrag drag = new InterfacePositionDrag();
    private volatile boolean active;
    private volatile boolean resetRequested;
    private volatile long lifecycle;
    private String diagnosticState;
    private InterfaceAreaPosition areaPosition;
    private InterfaceWindow positionedType;
    private Widget positionedRoot;
    private Widget positionedWindow;
    private Widget positionedModal;
    private Widget yieldedArea;
    private Widget yieldedRoot;
    private Widget yieldedWindow;
    private Widget yieldedModal;

    @Provides
    InterfacePositionConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(InterfacePositionConfig.class);
    }

    @Override
    protected void startUp()
    {
        lifecycle++;
        active = true;
        resetRequested = true;
        drag.reset();
        // Append after StretchedMode's coordinate translator; these are logical canvas pixels.
        mouseManager.registerMouseListener(drag);
    }

    @Override
    protected void shutDown()
    {
        active = false;
        long stopped = ++lifecycle;
        mouseManager.unregisterMouseListener(drag);
        drag.reset();
        clientThread.invokeLater(() ->
        {
            if (!active && lifecycle == stopped)
            {
                restore();
                resetRequested = false;
            }
        });
    }

    @Subscribe
    public void onBeforeRender(BeforeRender event)
    {
        if (!active)
        {
            return;
        }
        if (resetRequested)
        {
            restore();
            clearOwnershipYield();
            resetRequested = false;
            diagnosticState = null;
        }
        InterfaceWindow type = findWindow();
        if (type == null)
        {
            restore();
            reportState(null, "no unique enabled window", null, null, null, null);
            return;
        }
        Widget window = client.getWidget(type.windowId);
        Widget infinite = client.getWidget(type.rootId);
        Widget modal = infinite == null ? null : infinite.getParent();
        Widget area = modal == null ? null : modal.getParent();
        boolean nativeInteraction = previewVisible(type) || nativeDragInside(infinite);
        Dimension canvas = new Dimension(client.getCanvasWidth(), client.getCanvasHeight());
        Rectangle limits = new Rectangle(0, 0, canvas.width, canvas.height);
        if (client.getGameState() != GameState.LOGGED_IN || !client.isResized() || window == null
            || (window.isHidden() && !nativeInteraction) || infinite == null
            || (window != infinite && window.getParent() != infinite) || area == null
            || window.getWidthMode() != WidgetSizeMode.ABSOLUTE || window.getHeightMode() != WidgetSizeMode.ABSOLUTE
            || !knownForeground(area, modal, limits))
        {
            restore();
            reportState(type, "unsupported native layout", window, infinite, modal, area);
            return;
        }
        if (yieldedArea == area && yieldedRoot == infinite && yieldedWindow == window && yieldedModal == modal)
        {
            reportState(type, "yielding to another position owner", window, infinite, modal, area);
            return;
        }
        clearOwnershipYield();
        if (areaPosition != null && (areaPosition.widget != area || positionedWindow != window
            || positionedModal != modal || positionedType != type || positionedRoot != infinite))
        {
            restore();
        }
        if (nativeInteraction)
        {
            // Native resizing can hide the real window and draw a sibling preview. Keep only our
            // existing translation steady until it ends; never acquire or recenter a native gesture.
            drag.cancel();
            if (areaPosition != null && !areaPosition.stillOwned(client))
            {
                yieldPosition(area, infinite, window, modal);
            }
            reportState(type, "native move or resize in progress", window, infinite, modal, area);
            return;
        }
        if (areaPosition == null)
        {
            areaPosition = new InterfaceAreaPosition(area);
            positionedType = type;
            positionedRoot = infinite;
            positionedWindow = window;
            positionedModal = modal;
        }
        // Remove only our override for fresh native geometry, then restore it before rendering/input.
        // Revalidate this holder alone: no descendant sizes or native window script inputs are changed.
        if (!areaPosition.nativePosition(client)
            || area.getRelativeX() != area.getOriginalX() || area.getRelativeY() != area.getOriginalY())
        {
            yieldPosition(area, infinite, window, modal);
            reportState(type, "native position owned elsewhere", window, infinite, modal, area);
            return;
        }

        Rectangle nativeWindow = InterfacePositionGeometry.bounds(window);
        Dimension size = nativeWindow.getSize();
        if (size.width <= 0 || size.height <= 0 || limits.width < size.width || limits.height < size.height
            || !InterfacePositionGeometry.bounds(area).contains(nativeWindow)
            || !InterfacePositionGeometry.bounds(modal).contains(nativeWindow)
            || !InterfacePositionGeometry.bounds(infinite).contains(nativeWindow))
        {
            // A position-only translation cannot repair an already clipping native envelope.
            restore();
            reportState(type, "window exceeds native clipping bounds", window, infinite, modal, area);
            return;
        }
        if (occupiedSharedForeground(area, modal))
        {
            restore();
            reportState(type, "another foreground slot is occupied", window, infinite, modal, area);
            return;
        }

        InterfacePositionMode mode = type.mode(config);
        Point saved = mode == InterfacePositionMode.ALT_DRAG ? InterfacePositionGeometry.decode(type.savedPosition(config)) : null;
        Point target = saved == null ? InterfacePositionGeometry.centered(limits, size, canvas)
            : InterfacePositionGeometry.clamp(saved, limits, size);
        boolean draggable = canDrag(type);
        InterfacePositionDrag.Snapshot current = draggable ? snapshot(type, window, modal, limits) : null;
        InterfacePositionDrag.Update update = drag.poll(current);
        if (update != null)
        {
            target = update.point;
        }
        else if (!draggable)
        {
            drag.cancel();
        }

        Point force = InterfacePositionGeometry.safeForcedPosition(new Point(
            area.getRelativeX() + target.x - nativeWindow.x,
            area.getRelativeY() + target.y - nativeWindow.y), target, canvas, size);
        if (force == null)
        {
            restore();
            reportState(type, "translation outside API range", window, infinite, modal, area);
            return;
        }
        areaPosition.apply(force);
        reportState(type, "positioning", window, infinite, modal, area);
        if (update != null && update.released)
        {
            // Save the actual displayed position, including a possible one-pixel sentinel adjustment.
            Point displayed = InterfacePositionGeometry.bounds(window).getLocation();
            configManager.setConfiguration(InterfacePositionConfig.GROUP, type.savedKey, InterfacePositionGeometry.encode(displayed));
            if (mode != InterfacePositionMode.ALT_DRAG)
            {
                configManager.setConfiguration(InterfacePositionConfig.GROUP, type.modeKey, InterfacePositionMode.ALT_DRAG);
            }
        }
        drag.publish(draggable ? snapshot(type, window, modal, limits) : null);
    }

    private void reportState(InterfaceWindow type, String state, Widget window, Widget root, Widget holder, Widget area)
    {
        if (!log.isDebugEnabled())
        {
            return;
        }
        String next = type + ":" + state;
        if (next.equals(diagnosticState))
        {
            return;
        }
        diagnosticState = next;
        // Log only transitions, with geometry/IDs rather than widget text or account information.
        log.debug("Centered Interfaces {}: window={} root={} holder={} area={} canvas={}x{}",
            next, describe(window), describe(root), describe(holder), describe(area),
            client.getCanvasWidth(), client.getCanvasHeight());
    }

    private static String describe(Widget widget)
    {
        return widget == null ? "none" : (widget.getId() >>> 16) + ":" + (widget.getId() & 0xffff)
            + " " + InterfacePositionGeometry.bounds(widget)
            + " sizeModes=" + widget.getWidthMode() + "," + widget.getHeightMode();
    }

    private InterfaceWindow findWindow()
    {
        InterfaceWindow result = null;
        for (InterfaceWindow type : InterfaceWindow.values())
        {
            Widget window = client.getWidget(type.windowId);
            if (window == null || (window.isHidden() && !previewVisible(type)))
            {
                continue;
            }
            // Never choose between two visible windows or reposition a disabled one via a shared holder.
            if (result != null || !type.enabled(config))
            {
                return null;
            }
            result = type;
        }
        return result;
    }

    private boolean previewVisible(InterfaceWindow type)
    {
        Widget preview = type.resizePreviewId == -1 ? null : client.getWidget(type.resizePreviewId);
        return preview != null && !preview.isHidden();
    }

    private boolean nativeDragInside(Widget root)
    {
        if (root == null)
        {
            return false;
        }
        Widget dragged = client.getDraggedWidget();
        Set<Widget> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int depth = 0; dragged != null && depth < 32 && visited.add(dragged); depth++, dragged = dragged.getParent())
        {
            if (dragged == root)
            {
                return true;
            }
        }
        return false;
    }

    private void yieldPosition(Widget area, Widget root, Widget window, Widget modal)
    {
        yieldedArea = area;
        yieldedRoot = root;
        yieldedWindow = window;
        yieldedModal = modal;
        forgetPosition();
    }

    private boolean knownForeground(Widget area, Widget modal, Rectangle canvas)
    {
        int outerId;
        int rootId;
        if (area.getId() == InterfaceID.ToplevelOsrsStretch.HUD_CONTAINER_FRONT
            && (modal.getId() == InterfaceID.ToplevelOsrsStretch.MAINMODAL
                || modal.getId() == InterfaceID.ToplevelOsrsStretch.MAINCRM
                || modal.getId() == InterfaceID.ToplevelOsrsStretch.FLOATER))
        {
            outerId = InterfaceID.ToplevelOsrsStretch.VIEWPORT_TRACKER_FRONT;
            rootId = InterfaceID.ToplevelOsrsStretch.GAMEFRAME;
        }
        else if (area.getId() == InterfaceID.ToplevelPreEoc.HUD_CONTAINER_FRONT
            && (modal.getId() == InterfaceID.ToplevelPreEoc.MAINMODAL
                || modal.getId() == InterfaceID.ToplevelPreEoc.MAINCRM
                || modal.getId() == InterfaceID.ToplevelPreEoc.FLOATER))
        {
            outerId = InterfaceID.ToplevelPreEoc.VIEWPORT_TRACKER_FRONT;
            rootId = InterfaceID.ToplevelPreEoc.GAMEFRAME;
        }
        else
        {
            return false;
        }
        Widget outer = area.getParent();
        Widget root = outer == null ? null : outer.getParent();
        return outer != null && root != null && outer.getId() == outerId && root.getId() == rootId
            && canvas.equals(InterfacePositionGeometry.bounds(outer)) && canvas.equals(InterfacePositionGeometry.bounds(root))
            && area.getXPositionMode() == WidgetPositionMode.ABSOLUTE_LEFT
            && area.getYPositionMode() == WidgetPositionMode.ABSOLUTE_TOP;
    }

    private boolean occupiedSharedForeground(Widget area, Widget activeHolder)
    {
        // Supported windows may use any of these native slots. Inspect only the other slots:
        // counting our own FLOATER content as a competing interface prevents it from ever moving.
        int[] slots = area.getId() == InterfaceID.ToplevelOsrsStretch.HUD_CONTAINER_FRONT
            ? new int[] {InterfaceID.ToplevelOsrsStretch.MAINMODAL, InterfaceID.ToplevelOsrsStretch.MAINCRM,
                InterfaceID.ToplevelOsrsStretch.FLOATER}
            : new int[] {InterfaceID.ToplevelPreEoc.MAINMODAL, InterfaceID.ToplevelPreEoc.MAINCRM,
                InterfaceID.ToplevelPreEoc.FLOATER};
        for (int id : slots)
        {
            Widget sibling = client.getWidget(id);
            if (sibling != activeHolder && visibleContent(sibling,
                Collections.newSetFromMap(new IdentityHashMap<>()), 0))
            {
                return true;
            }
        }
        // The native optional DEBUG counter also follows this holder while the window is positioned.
        return false;
    }

    private static boolean visibleContent(Widget widget, Set<Widget> visited, int depth)
    {
        if (widget == null || widget.isHidden() || !visited.add(widget))
        {
            return false;
        }
        if (depth > 16 || widget.getType() != WidgetType.LAYER || widget.getContentType() != 0
            || hasActions(widget) || widget.getOnOpListener() != null
            || widget.getNoClickThrough() || widget.getNoScrollThrough())
        {
            return true;
        }
        for (Widget[] children : new Widget[][] {widget.getStaticChildren(), widget.getDynamicChildren(), widget.getNestedChildren()})
        {
            if (children != null)
            {
                for (Widget child : children)
                {
                    if (visibleContent(child, visited, depth + 1))
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean canDrag(InterfaceWindow type)
    {
        if (client.isMenuOpen() || client.getDraggedWidget() != null)
        {
            return false;
        }
        for (int id : type.modalIds)
        {
            Widget popup = client.getWidget(id);
            if (popup != null && !popup.isHidden())
            {
                return false;
            }
        }
        for (int id : type.popupHolderIds)
        {
            // These holders remain visible while empty; only populated content blocks dragging.
            if (visibleContent(client.getWidget(id), Collections.newSetFromMap(new IdentityHashMap<>()), 0))
            {
                return false;
            }
        }
        return true;
    }

    private InterfacePositionDrag.Snapshot snapshot(InterfaceWindow type, Widget window, Widget modal, Rectangle limits)
    {
        Rectangle bounds = InterfacePositionGeometry.bounds(window);
        Widget frame = client.getWidget(type.frameId);
        Rectangle title;
        if (type.titleId != -1)
        {
            Widget titleWidget = client.getWidget(type.titleId);
            title = titleWidget == null || titleWidget.isHidden() ? new Rectangle()
                : bounds.intersection(InterfacePositionGeometry.bounds(titleWidget));
        }
        else
        {
            // Native frame script 228 creates the title as dynamic TEXT child 1, including alternate themes.
            Widget frameTitle = frame == null || frame.isHidden() ? null : frame.getChild(1);
            if (frameTitle != null && !frameTitle.isHidden() && frameTitle.getType() == WidgetType.TEXT)
            {
                title = bounds.intersection(InterfacePositionGeometry.bounds(frameTitle));
            }
            else
            {
                Rectangle header = frame == null || frame.isHidden() ? new Rectangle() : InterfacePositionGeometry.bounds(frame);
                header.height = Math.min(header.height, 30);
                title = bounds.intersection(header);
            }
        }
        List<Rectangle> excluded = new ArrayList<>();
        Set<Widget> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        collectButtons(frame, excluded, visited, 0);
        for (int id : type.controlIds)
        {
            Widget control = client.getWidget(id);
            if (control != null && !control.isHidden())
            {
                excluded.add(InterfacePositionGeometry.bounds(control));
            }
        }
        String profile = configManager.getProfile() == null ? "" : Long.toString(configManager.getProfile().getId());
        return new InterfacePositionDrag.Snapshot(window, modal, limits, bounds, title, excluded, profile);
    }

    private static void collectButtons(Widget widget, List<Rectangle> excluded,
        Set<Widget> visited, int depth)
    {
        if (widget == null || widget.isHidden() || depth > 8 || !visited.add(widget))
        {
            return;
        }
        if (hasActions(widget) || widget.getOnOpListener() != null)
        {
            excluded.add(InterfacePositionGeometry.bounds(widget));
        }
        for (Widget[] children : new Widget[][] {widget.getStaticChildren(), widget.getDynamicChildren()})
        {
            if (children != null)
            {
                for (Widget child : children)
                {
                    collectButtons(child, excluded, visited, depth + 1);
                }
            }
        }
    }

    private static boolean hasActions(Widget widget)
    {
        String[] actions = widget.getActions();
        if (actions != null)
        {
            for (String action : actions)
            {
                if (action != null && !action.isEmpty())
                {
                    return true;
                }
            }
        }
        return false;
    }

    private void restore()
    {
        if (areaPosition != null)
        {
            areaPosition.nativePosition(client);
        }
        forgetPosition();
    }

    private void forgetPosition()
    {
        drag.cancel();
        areaPosition = null;
        positionedType = null;
        positionedRoot = null;
        positionedWindow = null;
        positionedModal = null;
    }

    private void clearOwnershipYield()
    {
        yieldedArea = null;
        yieldedRoot = null;
        yieldedWindow = null;
        yieldedModal = null;
    }

    private void requestReset()
    {
        drag.cancel();
        resetRequested = true;
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (InterfacePositionConfig.GROUP.equals(event.getGroup()))
        {
            for (InterfaceWindow type : InterfaceWindow.values())
            {
                if (type.resetsPosition(event.getKey()))
                {
                    requestReset();
                    break;
                }
            }
        }
    }

    @Subscribe
    public void onProfileChanged(ProfileChanged event)
    {
        requestReset();
    }

    @Subscribe
    public void onWidgetClosed(WidgetClosed event)
    {
        if ((positionedType != null && event.getGroupId() == positionedType.groupId())
            || (yieldedWindow != null && event.getGroupId() == (yieldedWindow.getId() >>> 16)))
        {
            restore();
            clearOwnershipYield();
        }
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() != GameState.LOGGED_IN)
        {
            requestReset();
        }
    }

    @Subscribe
    public void onFocusChanged(FocusChanged event)
    {
        if (!event.isFocused())
        {
            drag.cancel();
        }
    }
}
