package com.eriksonjthomas.interfaceposition;

import java.awt.Canvas;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.FocusChanged;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.input.MouseManager;
import org.junit.Test;
import org.mockito.Answers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class InterfacePositionPluginTest
{
    private static final Canvas CANVAS = new Canvas();

    @Test
    public void centeringMovesTheNativeBankItsClippingParentAndItemHitboxesTogether() throws Exception
    {
        Fixture f = new Fixture();
        assertEquals(new Rectangle(130, 122, 400, 300), f.bank.bounds());
        f.start();
        f.frame();
        assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
        assertEquals("The native modal size is unchanged", new Rectangle(285, 231, 900, 700), f.modal.bounds());
        assertEquals(new Rectangle(340, 320, 32, 32), f.item.widget.getBounds());
        assertTrue(f.modal.widget.getBounds().contains(f.item.widget.getBounds()));
        assertFalse(f.item.widget.getBounds().contains(175, 197));
        assertTrue(f.item.widget.getBounds().contains(345, 325));
        assertEquals("Moving the bank must retain the native item layout", 40, f.item.x);
        assertEquals(70, f.item.y);

        f.resize(700, 500);
        f.frame();
        assertEquals(new Rectangle(150, 100, 400, 300), f.bank.bounds());
        assertEquals(new Rectangle(190, 170, 32, 32), f.item.widget.getBounds());
        assertTrue("Alt-drag is available without first changing the mode", f.press(250, 110).isConsumed());
    }

    @Test
    public void draggingFromCenteredModeSwitchesToManualOnlyAfterSuccessfulRelease() throws Exception
    {
        Fixture f = new Fixture();
        f.start();
        f.frame();
        assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.mode);
        assertTrue(f.press(400, 260).isConsumed());
        assertTrue(f.move(520, 330).isConsumed());
        f.frame();
        assertEquals(new Rectangle(420, 320, 400, 300), f.bank.bounds());
        assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.mode);
        assertEquals("", f.saved);
        assertTrue(f.release(520, 330).isConsumed());
        f.frame();
        assertEquals(InterfacePositionMode.ALT_DRAG, f.mode);
        assertEquals("420,320", f.saved);
        f.frame();
        assertEquals("The next frame must not snap a released drag back to the center",
            new Rectangle(420, 320, 400, 300), f.bank.bounds());
        verify(f.configManager, times(1)).setConfiguration(InterfacePositionConfig.GROUP, "mode", InterfacePositionMode.ALT_DRAG);
        verify(f.configManager, times(1)).setConfiguration(InterfacePositionConfig.GROUP, "savedPosition", "420,320");
    }

    @Test
    public void altClickAndSmallTitleJitterDoNotSwitchCenteredModeOrOverwriteSavedPosition() throws Exception
    {
        for (int jitter : new int[]{0, 3})
        {
            Fixture f = new Fixture();
            f.saved = "100,150";
            f.start();
            f.frame();
            assertTrue(f.press(400, 260).isConsumed());
            assertTrue(f.move(400 + jitter, 260).isConsumed());
            f.frame();
            assertTrue(f.release(400 + jitter, 260).isConsumed());
            f.frame();
            assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.mode);
            assertEquals("100,150", f.saved);
            assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
            verify(f.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("mode"), any(InterfacePositionMode.class));
            verify(f.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("savedPosition"), any());
        }
    }

    @Test
    public void releasedDragSavesTheDisplayedPixelWhenTranslationHitsTheResetSentinel() throws Exception
    {
        Fixture f = new Fixture();
        f.start();
        f.frame();
        assertTrue(f.press(400, 260).isConsumed());
        assertTrue(f.release(209, 101).isConsumed());
        f.frame();
        Rectangle displayed = f.bank.bounds();
        assertTrue(Math.abs(displayed.x - 109) <= 1);
        assertTrue(Math.abs(displayed.y - 91) <= 1);
        assertTrue(f.area.forcedX != -1);
        assertTrue(f.area.forcedY != -1);
        assertEquals(displayed.getLocation(), InterfacePositionGeometry.decode(f.saved));
        assertEquals(InterfacePositionMode.ALT_DRAG, f.mode);
        for (int frame = 0; frame < 4; frame++)
        {
            f.frame();
            assertEquals("Replaying the saved position must preserve its displayed pixels", displayed, f.bank.bounds());
        }
    }

    @Test
    public void cancelledCenteredDragDoesNotChangeTheModeOrSavedPosition() throws Exception
    {
        for (boolean closeBank : new boolean[]{false, true})
        {
            Fixture f = new Fixture();
            f.saved = "100,150";
            f.start();
            f.frame();
            assertTrue(f.press(400, 260).isConsumed());
            assertTrue(f.move(520, 330).isConsumed());
            f.frame();
            if (closeBank)
            {
                f.plugin.onWidgetClosed(new WidgetClosed(InterfaceID.BANKMAIN, 0, true));
            }
            else
            {
                FocusChanged event = new FocusChanged();
                event.setFocused(false);
                f.plugin.onFocusChanged(event);
            }
            assertTrue(f.release(520, 330).isConsumed());
            f.frame();
            assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.mode);
            assertEquals("100,150", f.saved);
            assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
            verify(f.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("mode"), any(InterfacePositionMode.class));
            verify(f.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("savedPosition"), any());
        }
    }

    @Test
    public void manualPositionClampsOnResizeWithoutOverwritingTheSavedPosition() throws Exception
    {
        Fixture f = new Fixture();
        f.mode = InterfacePositionMode.ALT_DRAG;
        f.saved = "700,500";
        f.resize(1200, 900);
        f.start();
        f.frame();
        assertEquals(new Rectangle(700, 500, 400, 300), f.bank.bounds());
        f.resize(700, 500);
        f.frame();
        assertEquals(new Rectangle(300, 200, 400, 300), f.bank.bounds());
        assertEquals("The modal is translated without changing its size", 900, f.modal.width);
        assertEquals(700, f.modal.height);
        assertEquals("700,500", f.saved);
        f.resize(1200, 900);
        f.frame();
        assertEquals(new Rectangle(700, 500, 400, 300), f.bank.bounds());
        verify(f.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("savedPosition"), any());
    }

    @Test
    public void altTitleDragChangesRealWidgetCoordinatesAndSavesOnlyTheReleasedPosition() throws Exception
    {
        Fixture f = new Fixture();
        f.mode = InterfacePositionMode.ALT_DRAG;
        f.start();
        f.frame();
        assertTrue(f.press(400, 260).isConsumed());
        assertTrue(f.move(520, 330).isConsumed());
        f.frame();
        assertEquals(new Rectangle(420, 320, 400, 300), f.bank.bounds());
        assertEquals(new Rectangle(460, 390, 32, 32), f.item.widget.getBounds());
        assertEquals("", f.saved);
        assertTrue(f.release(520, 330).isConsumed());
        f.frame();
        assertEquals("420,320", f.saved);
        f.frame();
        verify(f.configManager, times(1)).setConfiguration(InterfacePositionConfig.GROUP, "savedPosition", "420,320");
        assertTrue(f.plugin.drag.mouseClicked(mouse(MouseEvent.MOUSE_CLICKED, 520, 330, 0, MouseEvent.BUTTON1)).isConsumed());

        f.plugin.onWidgetClosed(new WidgetClosed(InterfaceID.BANKMAIN, 0, true));
        assertEquals(new Rectangle(130, 122, 400, 300), f.bank.bounds());
        f.installBank();
        f.frame();
        assertEquals("A reopened bank uses the same profile's saved position",
            new Rectangle(420, 320, 400, 300), f.bank.bounds());
    }

    @Test
    public void titleControlsInventoryAndOpenPopupsKeepTheirNativeMouseBehavior() throws Exception
    {
        Fixture f = new Fixture();
        f.mode = InterfacePositionMode.ALT_DRAG;
        f.start();
        f.frame();
        assertFalse("The close button remains clickable", f.press(680, 260).isConsumed());
        assertFalse("Alt-clicking an item is not a window drag", f.press(350, 330).isConsumed());
        assertFalse(f.plugin.drag.mousePressed(mouse(MouseEvent.MOUSE_PRESSED, 400, 260, 0, MouseEvent.BUTTON1)).isConsumed());

        when(f.client.isMenuOpen()).thenReturn(true);
        f.frame();
        assertFalse(f.press(400, 260).isConsumed());
        when(f.client.isMenuOpen()).thenReturn(false);
        when(f.client.getDraggedWidget()).thenReturn(f.item.widget);
        f.frame();
        assertFalse(f.press(400, 260).isConsumed());
        when(f.client.getDraggedWidget()).thenReturn(null);
        Node popup = f.node(InterfaceID.Bankmain.INCINERATOR_CONFIRM, f.bank, 0, 0, 100, 100);
        f.frame();
        assertFalse(f.press(400, 260).isConsumed());
        popup.hidden = true;
        f.frame();
        assertTrue(f.press(400, 260).isConsumed());
    }

    @Test
    public void unavailableAndRelativeSizedBanksAreNotMutated() throws Exception
    {
        for (int condition = 0; condition < 6; condition++)
        {
            Fixture f = new Fixture();
            if (condition == 0) when(f.client.isResized()).thenReturn(false);
            if (condition == 1) when(f.client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
            if (condition == 2) f.bank.hidden = true;
            if (condition == 3) f.bank.widthMode = 1;
            if (condition == 4) f.bank.heightMode = 1;
            if (condition == 5) f.resize(300, 250);
            f.start();
            f.frame();
            assertEquals(new Rectangle(130, 122, 400, 300), f.bank.bounds());
            assertEquals(0, f.bank.revalidations);
            assertEquals(0, f.modal.revalidations);
            assertFalse(f.press(200, 132).isConsumed());
        }
    }

    @Test
    public void replacingTheOpenBankInvalidatesAQueuedDragWithoutClickingThrough() throws Exception
    {
        Fixture f = new Fixture();
        f.mode = InterfacePositionMode.ALT_DRAG;
        f.start();
        f.frame();
        assertTrue(f.press(400, 260).isConsumed());
        f.move(530, 350);
        Node removedBank = f.bank;
        int revalidations = removedBank.revalidations;
        f.installBank();
        f.frame();
        assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
        assertEquals("Stale widget objects must not be restored", revalidations, removedBank.revalidations);
        assertTrue(f.release(530, 350).isConsumed());
        f.frame();
        assertEquals("", f.saved);
        assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
    }

    @Test
    public void modeProfileFocusAndLogoutChangesCancelPendingDragPersistence() throws Exception
    {
        for (int change = 0; change < 4; change++)
        {
            Fixture f = new Fixture();
            f.mode = InterfacePositionMode.ALT_DRAG;
            f.saved = "150,160";
            f.start();
            f.frame();
            assertTrue(f.press(250, 170).isConsumed());
            f.move(500, 400);
            if (change == 0)
            {
                f.mode = InterfacePositionMode.ALWAYS_CENTERED;
                ConfigChanged event = new ConfigChanged();
                event.setGroup(InterfacePositionConfig.GROUP);
                event.setKey("mode");
                f.plugin.onConfigChanged(event);
            }
            else if (change == 1)
            {
                f.saved = "";
                f.plugin.onProfileChanged(new ProfileChanged());
            }
            else if (change == 2)
            {
                FocusChanged event = new FocusChanged();
                event.setFocused(false);
                f.plugin.onFocusChanged(event);
            }
            else
            {
                when(f.client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
                GameStateChanged event = new GameStateChanged();
                event.setGameState(GameState.LOGIN_SCREEN);
                f.plugin.onGameStateChanged(event);
            }
            assertTrue(f.release(500, 400).isConsumed());
            f.frame();
            verify(f.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("savedPosition"), any());
            Rectangle expected = change == 3 ? new Rectangle(130, 122, 400, 300)
                : change == 2 ? new Rectangle(150, 160, 400, 300) : new Rectangle(300, 250, 400, 300);
            assertEquals(expected, f.bank.bounds());
        }
    }

    @Test
    public void disableRestoresNativeLayoutAndDoesNotDiscardInterveningNativeChanges() throws Exception
    {
        Fixture f = new Fixture();
        f.start();
        f.frame();
        f.plugin.shutDown();
        verify(f.mouseManager).unregisterMouseListener(f.plugin.drag);
        assertEquals("Restoration is marshalled onto the client thread", new Rectangle(300, 250, 400, 300), f.bank.bounds());
        f.flushClientTasks();
        assertEquals(new Rectangle(130, 122, 400, 300), f.bank.bounds());
        assertEquals(new Rectangle(115, 103, 900, 700), f.modal.bounds());
        assertEquals(new Rectangle(170, 192, 32, 32), f.item.widget.getBounds());
        f.frame();
        assertEquals(new Rectangle(130, 122, 400, 300), f.bank.bounds());

        f.start();
        f.frame();
        // A native layout update after our last frame owns these new values.
        f.bank.widget.setPos(44, 55, 0, 0);
        f.modal.widget.setSize(850, 650, 0, 0);
        f.plugin.shutDown();
        f.flushClientTasks();
        assertEquals(44, f.bank.widget.getOriginalX());
        assertEquals(55, f.bank.widget.getOriginalY());
        assertEquals(850, f.modal.widget.getOriginalWidth());
        assertEquals(650, f.modal.widget.getOriginalHeight());
    }

    @Test
    public void deferredShutdownCannotRestoreReplacedWidgetsOrAReenabledPlugin() throws Exception
    {
        Fixture f = new Fixture();
        f.start();
        f.frame();
        f.plugin.shutDown();
        Node removedBank = f.bank;
        int previous = removedBank.revalidations;
        f.installBank();
        f.flushClientTasks();
        assertEquals(previous, removedBank.revalidations);
        assertEquals(0, f.bank.revalidations);
        assertEquals(new Rectangle(130, 122, 400, 300), f.bank.bounds());

        f.start();
        f.frame();
        f.plugin.shutDown();
        f.start();
        f.frame();
        f.flushClientTasks();
        assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
    }

    static MouseEvent mouse(int type, int x, int y, int modifiers, int button)
    {
        return new MouseEvent(CANVAS, type, 1L, modifiers, x, y, 1, false, button);
    }

    static final class Fixture
    {
        final Client client = mock(Client.class);
        final ClientThread clientThread = mock(ClientThread.class);
        final ConfigManager configManager = mock(ConfigManager.class);
        final MouseManager mouseManager = mock(MouseManager.class);
        final InterfacePositionConfig config = mock(InterfacePositionConfig.class);
        final InterfacePositionPlugin plugin = new InterfacePositionPlugin();
        final Map<Integer, Widget> widgets = new HashMap<>();
        final List<Runnable> clientTasks = new ArrayList<>();
        final int layoutGroup;
        final Node root;
        final Node area;
        Node modal;
        Node bank;
        Node item;
        InterfacePositionMode mode = InterfacePositionMode.ALWAYS_CENTERED;
        String saved = "";
        int canvasWidth = 1000;
        int canvasHeight = 800;

        Fixture()
        {
            this(161);
        }

        Fixture(int layoutGroup)
        {
            this.layoutGroup = layoutGroup;
            when(client.getWidget(anyInt())).thenAnswer(i -> widgets.get(i.<Integer>getArgument(0)));
            when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
            when(client.isResized()).thenReturn(true);
            when(client.getCanvasWidth()).thenAnswer(i -> canvasWidth);
            when(client.getCanvasHeight()).thenAnswer(i -> canvasHeight);
            when(config.bankEnabled()).thenReturn(true);
            when(config.mode()).thenAnswer(i -> mode);
            when(config.savedPosition()).thenAnswer(i -> saved);
            doAnswer(i -> { saved = i.getArgument(2).toString(); return null; }).when(configManager)
                .setConfiguration(eq(InterfacePositionConfig.GROUP), eq("savedPosition"), any());
            doAnswer(i ->
            {
                mode = i.getArgument(2);
                ConfigChanged event = new ConfigChanged();
                event.setGroup(InterfacePositionConfig.GROUP);
                event.setKey("mode");
                plugin.onConfigChanged(event);
                return null;
            }).when(configManager).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("mode"), any(InterfacePositionMode.class));
            doAnswer(i -> { clientTasks.add(i.getArgument(0)); return null; }).when(clientThread)
                .invokeLater(any(Runnable.class));
            plugin.client = client;
            plugin.clientThread = clientThread;
            plugin.configManager = configManager;
            plugin.mouseManager = mouseManager;
            plugin.config = config;
            root = node((layoutGroup << 16) | (layoutGroup == 164 ? 66 : 34), null, 0, 0, 1000, 800);
            Node layer = node((layoutGroup << 16) | (layoutGroup == 164 ? 91 : 94), root, 0, 0, 1000, 800);
            area = node((layoutGroup << 16) | 15, layer, 20, 30, 960, 740);
            area.scrollX = 5;
            area.scrollY = 7;
            installBank();
        }

        void installBank()
        {
            modal = node((layoutGroup << 16) | 16, area, 100, 80, 900, 700);
            modal.scrollX = 3;
            modal.scrollY = 4;
            Node infinite = node(InterfaceID.Bankmain.INFINITE, modal, 8, 10, 600, 500);
            infinite.scrollX = 2;
            infinite.scrollY = 1;
            bank = node(InterfaceID.Bankmain.UNIVERSE, infinite, 12, 14, 400, 300);
            node(InterfaceID.Bankmain.TITLE, bank, 30, 4, 365, 24);
            Node frame = node(InterfaceID.Bankmain.FRAME, bank, 0, 0, 400, 300);
            Node close = node(9_000_002, frame, 370, 4, 25, 24);
            close.actions = new String[]{"Close"};
            frame.children = new Widget[]{close.widget};
            item = node(9_000_003, bank, 40, 70, 32, 32);
        }

        Node node(int id, Node parent, int x, int y, int width, int height)
        {
            Node node = new Node(id, parent, x, y, width, height);
            widgets.put(id, node.widget);
            return node;
        }

        void resize(int width, int height)
        {
            canvasWidth = width;
            canvasHeight = height;
            root.width = root.originalWidth = width;
            root.height = root.originalHeight = height;
            area.parent.width = area.parent.originalWidth = width;
            area.parent.height = area.parent.originalHeight = height;
            area.width = area.originalWidth = width - 40;
            area.height = area.originalHeight = height - 60;
        }

        void start() throws Exception
        {
            plugin.startUp();
            verify(mouseManager, org.mockito.Mockito.atLeastOnce()).registerMouseListener(plugin.drag);
        }

        void frame() { plugin.onBeforeRender(new BeforeRender()); }
        void flushClientTasks()
        {
            List<Runnable> pending = new ArrayList<>(clientTasks);
            clientTasks.clear();
            pending.forEach(Runnable::run);
        }
        MouseEvent press(int x, int y)
        {
            return plugin.drag.mousePressed(mouse(MouseEvent.MOUSE_PRESSED, x, y, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1));
        }
        MouseEvent move(int x, int y)
        {
            return plugin.drag.mouseDragged(mouse(MouseEvent.MOUSE_DRAGGED, x, y, 0, MouseEvent.NOBUTTON));
        }
        MouseEvent release(int x, int y)
        {
            return plugin.drag.mouseReleased(mouse(MouseEvent.MOUSE_RELEASED, x, y, 0, MouseEvent.BUTTON1));
        }
    }

    /** Mutable public widget properties, with native drawing and hit testing sharing the parent layout. */
    static final class Node
    {
        final Widget widget;
        final Node parent;
        int x, y, width, height, originalX, originalY, originalWidth, originalHeight;
        int xMode, yMode, widthMode, heightMode, scrollX, scrollY, revalidations;
        int forcedX = -1, forcedY = -1;
        boolean hidden;
        String[] actions;
        Widget[] children;
        Widget[] dynamicChildren;
        Object[] onOp;
        int type;
        String text = "";

        Node(int id, Node parent, int x, int y, int width, int height)
        {
            this.parent = parent;
            this.x = this.originalX = x;
            this.y = this.originalY = y;
            this.width = this.originalWidth = width;
            this.height = this.originalHeight = height;
            widget = mock(Widget.class, invocation ->
            {
                switch (invocation.getMethod().getName())
                {
                    case "getId": return id;
                    case "getParent": return parent == null ? null : parent.widget;
                    case "getRelativeX": return this.x;
                    case "getRelativeY": return this.y;
                    case "getWidth": return this.width;
                    case "getHeight": return this.height;
                    case "getOriginalX": return originalX;
                    case "getOriginalY": return originalY;
                    case "getOriginalWidth": return originalWidth;
                    case "getOriginalHeight": return originalHeight;
                    case "getXPositionMode": return xMode;
                    case "getYPositionMode": return yMode;
                    case "getWidthMode": return widthMode;
                    case "getHeightMode": return heightMode;
                    case "getScrollX": return scrollX;
                    case "getScrollY": return scrollY;
                    case "isHidden": return hidden;
                    case "getActions": return actions;
                    case "getOnOpListener": return onOp;
                    case "getType": return type;
                    case "getText": return text;
                    case "getDynamicChildren": return dynamicChildren;
                    case "getChild":
                        int index = invocation.getArgument(0);
                        return dynamicChildren != null && index >= 0 && index < dynamicChildren.length ? dynamicChildren[index] : null;
                    case "getStaticChildren": return children;
                    case "getBounds": return bounds();
                    case "setForcedPosition":
                        forcedX = invocation.getArgument(0);
                        forcedY = invocation.getArgument(1);
                        if (forcedX != -1) this.x = forcedX;
                        if (forcedY != -1) this.y = forcedY;
                        return null;
                    case "setPos":
                        originalX = invocation.getArgument(0);
                        originalY = invocation.getArgument(1);
                        if (invocation.getArguments().length == 4)
                        {
                            xMode = invocation.getArgument(2);
                            yMode = invocation.getArgument(3);
                        }
                        return invocation.getMock();
                    case "setSize":
                        originalWidth = invocation.getArgument(0);
                        originalHeight = invocation.getArgument(1);
                        if (invocation.getArguments().length == 4)
                        {
                            widthMode = invocation.getArgument(2);
                            heightMode = invocation.getArgument(3);
                        }
                        return invocation.getMock();
                    case "revalidate":
                    case "revalidateScroll":
                        this.x = forcedX == -1 ? originalX : forcedX;
                        this.y = forcedY == -1 ? originalY : forcedY;
                        this.width = originalWidth;
                        this.height = originalHeight;
                        revalidations++;
                        return null;
                    default: return Answers.RETURNS_DEFAULTS.answer(invocation);
                }
            });
        }

        Rectangle bounds()
        {
            Rectangle result = new Rectangle(x, y, width, height);
            if (parent != null)
            {
                Rectangle outer = parent.bounds();
                result.translate(outer.x - parent.scrollX, outer.y - parent.scrollY);
            }
            return result;
        }
    }
}
