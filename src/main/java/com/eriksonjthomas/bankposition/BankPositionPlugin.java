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
package com.eriksonjthomas.bankposition;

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

@PluginDescriptor(
    name = "Bank Position",
    configName = BankPositionConfig.GROUP,
    description = "Center the bank or Alt-drag its title to a saved position in resizable mode",
    tags = {"bank", "position", "center", "drag"},
    conflicts = {"Improved Banking", "Flexible Bank"},
    enabledByDefault = true
)
public class BankPositionPlugin extends Plugin
{
    @Inject Client client;
    @Inject ClientThread clientThread;
    @Inject BankPositionConfig config;
    @Inject ConfigManager configManager;
    @Inject MouseManager mouseManager;

    final BankPositionDrag drag = new BankPositionDrag();
    private volatile boolean active;
    private volatile boolean resetRequested;
    private volatile long lifecycle;
    private BankAreaPosition areaPosition;
    private Widget positionedBank;
    private Widget positionedModal;
    private Widget yieldedArea;
    private Widget yieldedBank;
    private Widget yieldedModal;

    @Provides
    BankPositionConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(BankPositionConfig.class);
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
        }
        Widget bank = client.getWidget(InterfaceID.Bankmain.UNIVERSE);
        Widget infinite = client.getWidget(InterfaceID.Bankmain.INFINITE);
        Widget modal = infinite == null ? null : infinite.getParent();
        Widget area = modal == null ? null : modal.getParent();
        Dimension canvas = new Dimension(client.getCanvasWidth(), client.getCanvasHeight());
        Rectangle limits = new Rectangle(0, 0, canvas.width, canvas.height);
        if (client.getGameState() != GameState.LOGGED_IN || !client.isResized() || bank == null
            || bank.isHidden() || infinite == null || bank.getParent() != infinite || area == null
            || bank.getWidthMode() != WidgetSizeMode.ABSOLUTE || bank.getHeightMode() != WidgetSizeMode.ABSOLUTE
            || !knownForeground(area, modal, limits))
        {
            restore();
            return;
        }
        if (yieldedArea == area && yieldedBank == bank && yieldedModal == modal)
        {
            return;
        }
        clearOwnershipYield();
        if (areaPosition != null && (areaPosition.widget != area || positionedBank != bank || positionedModal != modal))
        {
            restore();
        }
        if (areaPosition == null)
        {
            areaPosition = new BankAreaPosition(area);
            positionedBank = bank;
            positionedModal = modal;
        }
        // Remove only our override for fresh native geometry, then restore it before rendering/input.
        // Revalidate this holder alone: no descendant sizes or native bank script inputs are changed.
        if (!areaPosition.nativePosition(client)
            || area.getRelativeX() != area.getOriginalX() || area.getRelativeY() != area.getOriginalY())
        {
            yieldedArea = area;
            yieldedBank = bank;
            yieldedModal = modal;
            forgetPosition();
            return;
        }

        Rectangle nativeBank = BankPositionGeometry.bounds(bank);
        Dimension size = nativeBank.getSize();
        if (size.width <= 0 || size.height <= 0 || limits.width < size.width || limits.height < size.height
            || !BankPositionGeometry.bounds(area).contains(nativeBank)
            || !BankPositionGeometry.bounds(modal).contains(nativeBank)
            || !BankPositionGeometry.bounds(infinite).contains(nativeBank)
            || occupiedSharedForeground(area))
        {
            // A position-only translation cannot repair an already clipping or occupied native envelope.
            restore();
            return;
        }

        BankPositionMode mode = config.mode();
        Point saved = mode == BankPositionMode.ALT_DRAG ? BankPositionGeometry.decode(config.savedPosition()) : null;
        Point target = saved == null ? BankPositionGeometry.centered(limits, size, canvas)
            : BankPositionGeometry.clamp(saved, limits, size);
        boolean draggable = canDrag();
        BankPositionDrag.Snapshot current = draggable ? snapshot(bank, modal, limits) : null;
        BankPositionDrag.Update update = drag.poll(current);
        if (update != null)
        {
            target = update.point;
        }
        else if (!draggable)
        {
            drag.cancel();
        }

        Point force = BankPositionGeometry.safeForcedPosition(new Point(
            area.getRelativeX() + target.x - nativeBank.x,
            area.getRelativeY() + target.y - nativeBank.y), target, canvas, size);
        if (force == null)
        {
            restore();
            return;
        }
        areaPosition.apply(force);
        if (update != null && update.released)
        {
            // Save the actual displayed position, including a possible one-pixel sentinel adjustment.
            Point displayed = BankPositionGeometry.bounds(bank).getLocation();
            configManager.setConfiguration(BankPositionConfig.GROUP, "savedPosition", BankPositionGeometry.encode(displayed));
            if (mode != BankPositionMode.ALT_DRAG)
            {
                configManager.setConfiguration(BankPositionConfig.GROUP, "mode", BankPositionMode.ALT_DRAG);
            }
        }
        drag.publish(draggable ? snapshot(bank, modal, limits) : null);
    }

    private boolean knownForeground(Widget area, Widget modal, Rectangle canvas)
    {
        int group = area.getId() >>> 16;
        int outerId;
        int rootId;
        if (area.getId() == InterfaceID.ToplevelOsrsStretch.HUD_CONTAINER_FRONT
            && modal.getId() == InterfaceID.ToplevelOsrsStretch.MAINMODAL)
        {
            outerId = (group << 16) | 94;
            rootId = (group << 16) | 34;
        }
        else if (area.getId() == InterfaceID.ToplevelPreEoc.HUD_CONTAINER_FRONT
            && modal.getId() == InterfaceID.ToplevelPreEoc.MAINMODAL)
        {
            outerId = (group << 16) | 91;
            rootId = (group << 16) | 66;
        }
        else
        {
            return false;
        }
        Widget outer = area.getParent();
        Widget root = outer == null ? null : outer.getParent();
        return outer != null && root != null && outer.getId() == outerId && root.getId() == rootId
            && canvas.equals(BankPositionGeometry.bounds(outer)) && canvas.equals(BankPositionGeometry.bounds(root))
            && area.getXPositionMode() == WidgetPositionMode.ABSOLUTE_LEFT
            && area.getYPositionMode() == WidgetPositionMode.ABSOLUTE_TOP;
    }

    private boolean occupiedSharedForeground(Widget area)
    {
        int group = area.getId() & 0xffff0000;
        // MAINCRM and FLOATER share this holder. Empty native containers are harmless; live content is not.
        for (int child : new int[] {17, 18})
        {
            if (visibleContent(client.getWidget(group | child),
                Collections.newSetFromMap(new IdentityHashMap<>()), 0))
            {
                return true;
            }
        }
        // The native optional DEBUG counter also follows this holder while the bank is positioned.
        return false;
    }

    private static boolean visibleContent(Widget widget, Set<Widget> visited, int depth)
    {
        if (widget == null || widget.isHidden() || !visited.add(widget))
        {
            return false;
        }
        if (depth > 16 || widget.getType() != WidgetType.LAYER || widget.getContentType() != 0
            || widget.getActions() != null || widget.getOnOpListener() != null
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

    private boolean canDrag()
    {
        if (client.isMenuOpen() || client.getDraggedWidget() != null)
        {
            return false;
        }
        for (int id : new int[] {InterfaceID.Bankmain.INCINERATOR_CONFIRM,
            InterfaceID.Bankmain.BANKTAGS_POPUP_STRINGEXPORT_CONTAINER})
        {
            Widget popup = client.getWidget(id);
            if (popup != null && !popup.isHidden())
            {
                return false;
            }
        }
        return true;
    }

    private BankPositionDrag.Snapshot snapshot(Widget bank, Widget modal, Rectangle limits)
    {
        Rectangle bounds = BankPositionGeometry.bounds(bank);
        Widget titleWidget = client.getWidget(InterfaceID.Bankmain.TITLE);
        Rectangle title = titleWidget == null || titleWidget.isHidden() ? new Rectangle()
            : bounds.intersection(BankPositionGeometry.bounds(titleWidget));
        List<Rectangle> excluded = new ArrayList<>();
        Set<Widget> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        collectButtons(client.getWidget(InterfaceID.Bankmain.FRAME), excluded, visited, 0);
        for (int id : new int[] {InterfaceID.Bankmain.BANK_TUT, InterfaceID.Bankmain.CAPACITY_LAYER,
            InterfaceID.Bankmain.MENU_BUTTON, InterfaceID.Bankmain.WORNITEMS_BUTTON,
            InterfaceID.Bankmain.POPUP_BUTTON_IN, InterfaceID.Bankmain.POPUP_BUTTON_OUT,
            InterfaceID.Bankmain.POTIONSTORE_BUTTON, InterfaceID.Bankmain.BANKTUT_TOGGLE})
        {
            Widget control = client.getWidget(id);
            if (control != null && !control.isHidden())
            {
                excluded.add(BankPositionGeometry.bounds(control));
            }
        }
        String profile = configManager.getProfile() == null ? "" : Long.toString(configManager.getProfile().getId());
        return new BankPositionDrag.Snapshot(bank, modal, limits, bounds, title, excluded, profile);
    }

    private static void collectButtons(Widget widget, List<Rectangle> excluded,
        Set<Widget> visited, int depth)
    {
        if (widget == null || widget.isHidden() || depth > 8 || !visited.add(widget))
        {
            return;
        }
        if (widget.getActions() != null || widget.getOnOpListener() != null)
        {
            excluded.add(BankPositionGeometry.bounds(widget));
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
        positionedBank = null;
        positionedModal = null;
    }

    private void clearOwnershipYield()
    {
        yieldedArea = null;
        yieldedBank = null;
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
        if (BankPositionConfig.GROUP.equals(event.getGroup()) && "mode".equals(event.getKey()))
        {
            requestReset();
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
        if (event.getGroupId() == InterfaceID.BANKMAIN)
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
