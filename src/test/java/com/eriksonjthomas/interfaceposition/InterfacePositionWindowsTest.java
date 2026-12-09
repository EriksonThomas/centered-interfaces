package com.eriksonjthomas.interfaceposition;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.events.ConfigChanged;
import org.junit.Test;

import static com.eriksonjthomas.interfaceposition.InterfacePositionPluginTest.Fixture;
import static com.eriksonjthomas.interfaceposition.InterfacePositionPluginTest.Node;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Resolved native-widget contracts, with deliberately varied canvas and window sizes. */
public class InterfacePositionWindowsTest
{
    @Test
    public void bothNewWindowsCenterAcrossCanvasShapesWithoutResizingTheirContent() throws Exception
    {
        for (Target target : Target.values())
        {
            for (int[] canvas : new int[][]{{1280, 800}, {780, 1100}})
            {
                Windows f = new Windows();
                f.base.resize(canvas[0], canvas[1]);
                Window window = f.open(target);
                Rectangle original = window.window.bounds();
                Rectangle contentOriginal = window.content.bounds();
                f.base.start();
                for (int frame = 0; frame < 8; frame++)
                {
                    f.base.frame();
                    Rectangle expected = centered(f.base, window.window);
                    assertEquals(expected, window.window.bounds());
                    assertEquals(original.getSize(), window.window.bounds().getSize());
                    assertEquals(contentOriginal.width, window.content.width);
                    assertEquals(contentOriginal.height, window.content.height);
                    assertEquals(new Rectangle(expected.x + 40, expected.y + 70, 32, 32), window.content.bounds());
                    assertTrue(window.content.bounds().contains(expected.x + 45, expected.y + 75));
                    assertTrue(f.base.modal.bounds().contains(window.window.bounds()));
                    assertEquals(0, window.window.revalidations);
                    assertEquals(0, window.content.revalidations);
                }
            }
        }
    }

    @Test
    public void aCompletedDragChangesOnlyThatWindowsModeAndSavedPosition() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            f.base.saved = "80,90";
            f.saved.put(other(target), "60,70");
            Window window = f.open(target);
            f.base.start();
            f.base.frame();
            Point title = titlePoint(window);
            Point destination = new Point(window.window.bounds().x + 80, window.window.bounds().y + 35);
            assertTrue(f.base.press(title.x, title.y).isConsumed());
            assertTrue(f.base.move(title.x + 80, title.y + 35).isConsumed());
            f.base.frame();
            assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.modes.get(target));
            assertEquals("", f.saved.get(target));
            assertTrue(f.base.release(title.x + 80, title.y + 35).isConsumed());
            f.base.frame();
            assertEquals(destination, window.window.bounds().getLocation());
            assertEquals(InterfacePositionGeometry.encode(destination), f.saved.get(target));
            assertEquals(InterfacePositionMode.ALT_DRAG, f.modes.get(target));
            assertEquals("80,90", f.base.saved);
            assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.base.mode);
            assertEquals("60,70", f.saved.get(other(target)));
            assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.modes.get(other(target)));
            f.base.frame();
            assertEquals(destination, window.window.bounds().getLocation());
            verify(f.base.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("savedPosition"), any());
            verify(f.base.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("mode"), any());
        }
    }

    @Test
    public void reopeningEachInterfaceRestoresItsOwnSavedPositionIncludingTheLegacyBankKeys() throws Exception
    {
        Windows f = new Windows();
        f.base.mode = InterfacePositionMode.ALT_DRAG;
        f.base.saved = "100,110";
        f.modes.put(Target.SLAYER, InterfacePositionMode.ALT_DRAG);
        f.saved.put(Target.SLAYER, "200,210");
        f.modes.put(Target.SETTINGS, InterfacePositionMode.ALT_DRAG);
        f.saved.put(Target.SETTINGS, "300,80");
        f.base.start();
        for (int repeat = 0; repeat < 2; repeat++)
        {
            f.openBank();
            f.base.frame();
            assertEquals(new Point(100, 110), f.base.bank.bounds().getLocation());
            Window slayer = f.open(Target.SLAYER);
            f.base.frame();
            assertEquals(new Point(200, 210), slayer.window.bounds().getLocation());
            Window settings = f.open(Target.SETTINGS);
            f.base.frame();
            assertEquals(new Point(300, 80), settings.window.bounds().getLocation());
        }
        assertEquals("rsabBankPosition", InterfacePositionConfig.GROUP);
    }

    @Test
    public void changingInterfacesDuringADragCancelsSavingAndConsumesTheOldGesture() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            Window first = f.open(target);
            f.base.start();
            f.base.frame();
            Point title = titlePoint(first);
            assertTrue(f.base.press(title.x, title.y).isConsumed());
            assertTrue(f.base.move(title.x + 70, title.y + 40).isConsumed());
            f.base.frame();
            Window second = f.open(other(target));
            f.base.frame();
            assertTrue(f.base.release(title.x + 70, title.y + 40).isConsumed());
            f.base.frame();
            assertEquals(centered(f.base, second.window), second.window.bounds());
            assertEquals("", f.saved.get(target));
            assertEquals("", f.saved.get(other(target)));
            assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.modes.get(target));
            assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.modes.get(other(target)));
        }
    }

    @Test
    public void disablingAnInterfaceRestoresItAndLeavesTheOtherInterfacesAvailable() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            Window window = f.open(target);
            Rectangle nativeBounds = window.window.bounds();
            f.base.start();
            f.base.frame();
            Point title = titlePoint(window);
            assertTrue(f.base.press(title.x, title.y).isConsumed());
            f.base.move(title.x + 50, title.y + 30);
            f.enabled.put(target, false);
            f.changed(target.enabledKey);
            f.base.frame();
            assertEquals(nativeBounds, window.window.bounds());
            assertTrue(f.base.release(title.x + 50, title.y + 30).isConsumed());
            f.base.frame();
            assertEquals("", f.saved.get(target));
            title = titlePoint(window);
            assertFalse(f.base.press(title.x, title.y).isConsumed());
            Window next = f.open(other(target));
            f.base.frame();
            assertEquals(centered(f.base, next.window), next.window.bounds());
        }
    }

    @Test
    public void closeEventsRestoreEachWindowAndCancelAnUnfinishedDrag() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            Window window = f.open(target);
            Rectangle nativeBounds = window.window.bounds();
            f.base.start();
            f.base.frame();
            Point title = titlePoint(window);
            assertTrue(f.base.press(title.x, title.y).isConsumed());
            f.base.move(title.x + 50, title.y + 30);
            f.base.plugin.onWidgetClosed(new WidgetClosed(target.rootId >>> 16, 0, true));
            assertEquals(nativeBounds, window.window.bounds());
            window.window.hidden = true;
            assertTrue(f.base.release(title.x + 50, title.y + 30).isConsumed());
            f.base.frame();
            assertEquals("", f.saved.get(target));
        }
    }

    @Test
    public void emptyNativePopupLayersPermitDraggingButActivePopupContentDoesNot() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            Window window = f.open(target);
            Node popup = f.base.node(target.popupId, window.window, 0, 0, window.window.width, window.window.height);
            f.base.start();
            f.base.frame();
            Point title = titlePoint(window);
            assertTrue("Empty visible native popup holders are normal", f.base.press(title.x, title.y).isConsumed());
            f.base.release(title.x, title.y);
            f.base.frame();
            Node message = f.base.node(9_100_020, popup, 20, 50, 200, 50);
            message.type = WidgetType.TEXT;
            message.text = "Confirmation";
            popup.dynamicChildren = new Widget[]{message.widget};
            f.base.frame();
            assertFalse("Do not drag behind a visible popup", f.base.press(title.x, title.y).isConsumed());
            message.hidden = true;
            f.base.frame();
            assertTrue("Closing popup content restores title dragging", f.base.press(title.x, title.y).isConsumed());
        }
    }

    @Test
    public void nativeConfirmationAndDropdownLayersBlockTitleDragOnlyWhileVisible() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            Window window = f.open(target);
            int id = target == Target.SLAYER ? InterfaceID.SlayerRewards.CONFIRM : InterfaceID.Settings.DROPDOWN_CONTAINER;
            Node blocker = f.base.node(id, window.window, 20, 50, 200, 180);
            blocker.hidden = true;
            f.base.start();
            f.base.frame();
            Point title = titlePoint(window);
            assertTrue(f.base.press(title.x, title.y).isConsumed());
            f.base.release(title.x, title.y);
            f.base.frame();
            blocker.hidden = false;
            f.base.frame();
            assertFalse(f.base.press(title.x, title.y).isConsumed());
        }
    }

    @Test
    public void headerButtonsAndContentKeepTheirNativeInputWhileTheTitleIsDraggable() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            Window window = f.open(target);
            f.base.start();
            f.base.frame();
            Rectangle close = window.close.bounds();
            assertFalse("Close must remain clickable", f.base.press(close.x + 2, close.y + 2).isConsumed());
            Rectangle content = window.content.bounds();
            assertFalse("Content clicks are not title drags", f.base.press(content.x + 2, content.y + 2).isConsumed());
            if (target == Target.SETTINGS)
            {
                for (int id : new int[]{InterfaceID.Settings.TOOLTIP_INSIDE_IF_CLICKZONE,
                    InterfaceID.Settings.DECLUTTER_BUTTON_CLICKZONE})
                {
                    Rectangle button = f.base.widgets.get(id).getBounds();
                    assertFalse("Settings header controls remain native", f.base.press(button.x + 2, button.y + 2).isConsumed());
                }
            }
            Point title = titlePoint(window);
            assertTrue(f.base.press(title.x, title.y).isConsumed());
        }
    }

    @Test
    public void unrelatedAndMalformedWindowsDoNotReceivePositionOverrides() throws Exception
    {
        Windows f = new Windows();
        f.base.bank.hidden = true;
        Node unrelated = f.base.node(9_100_100, f.base.modal, 10, 10, 300, 200);
        Rectangle nativeBounds = unrelated.bounds();
        f.base.start();
        f.base.frame();
        assertEquals(nativeBounds, unrelated.bounds());
        assertEquals(-1, f.base.area.forcedX);
        for (Target target : Target.values())
        {
            Window valid = f.open(target);
            valid.window.hidden = true;
            // Correct group ID alone does not authorize moving a window under a different parent.
            Node malformed = f.base.node(target.windowId, f.base.modal, 10, 10, 300, 200);
            Rectangle before = malformed.bounds();
            f.base.frame();
            assertEquals(before, malformed.bounds());
            assertEquals(-1, f.base.area.forcedX);
            malformed.hidden = true;
        }
    }

    @Test
    public void closingAYieldedWindowAllowsTheSameNativeObjectsToBeReopened() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            Window window = f.open(target);
            f.base.start();
            f.base.frame();
            f.base.area.widget.setForcedPosition(333, 222);
            f.base.frame();
            assertEquals("Do not clear a later owner's override", 333, f.base.area.x);
            assertEquals(222, f.base.area.y);
            f.base.plugin.onWidgetClosed(new WidgetClosed(target.rootId >>> 16, 0, true));
            assertEquals("Closing must still leave the other owner's override alone", 333, f.base.area.x);
            window.window.hidden = true;
            f.base.frame();
            f.base.area.widget.setForcedPosition(-1, -1);
            f.base.area.widget.revalidate();
            window.window.hidden = false;
            f.base.frame();
            assertEquals("A reopened native interface may reuse its widget objects",
                centered(f.base, window.window), window.window.bounds());
            Point title = titlePoint(window);
            assertTrue(f.base.press(title.x, title.y).isConsumed());
        }
    }

    @Test
    public void nativeTitleBoundsExcludeRowsBelowTheHeader() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            Window window = f.open(target);
            Widget title = f.base.widgets.get(target.frameId).getChild(1);
            f.base.start();
            f.base.frame();
            Rectangle titleBounds = title.getBounds();
            int center = titleBounds.x + titleBounds.width / 2;
            assertFalse(f.base.press(center, titleBounds.y + titleBounds.height + 1).isConsumed());
            assertTrue(f.base.press(center, titleBounds.y + 2).isConsumed());
        }
    }

    @Test
    public void nativeHeightChangesArePreservedAndRecenteredWithoutAccumulatingShrinkage() throws Exception
    {
        for (Target target : Target.values())
        {
            Windows f = new Windows();
            f.base.resize(1000, 1200);
            f.base.modal.height = f.base.modal.originalHeight = 1050;
            Window window = f.open(target);
            Node root = window.window.parent;
            root.height = root.originalHeight = 1000;
            f.base.start();
            for (int height : new int[]{325, 600, 800, 334})
            {
                window.window.height = window.window.originalHeight = height;
                for (int iteration = 0; iteration < 6; iteration++)
                {
                    f.base.frame();
                    assertEquals(height, window.window.height);
                    assertEquals(height, window.window.originalHeight);
                    assertEquals(centered(f.base, window.window), window.window.bounds());
                    assertEquals(0, window.window.revalidations);
                }
            }
        }
    }

    @Test
    public void sharedHolderIsNotMovedWhenTwoSupportedWindowsAreVisible() throws Exception
    {
        Windows f = new Windows();
        Window slayer = f.open(Target.SLAYER);
        Window settings = f.open(Target.SETTINGS);
        slayer.window.hidden = false;
        Rectangle slayerNative = slayer.window.bounds();
        Rectangle settingsNative = settings.window.bounds();
        f.base.start();
        f.base.frame();
        assertEquals(slayerNative, slayer.window.bounds());
        assertEquals(settingsNative, settings.window.bounds());
        assertEquals(-1, f.base.area.forcedX);
        f.enabled.put(Target.SLAYER, false);
        f.base.frame();
        assertEquals("A disabled visible window must not move indirectly", slayerNative, slayer.window.bounds());
        assertEquals(settingsNative, settings.window.bounds());
    }

    private static Point titlePoint(Window window)
    {
        Rectangle bounds = window.window.bounds();
        return new Point(bounds.x + bounds.width / 2, bounds.y + 12);
    }

    private static Rectangle centered(Fixture f, Node window)
    {
        return new Rectangle((f.canvasWidth - window.width) / 2,
            (f.canvasHeight - window.height) / 2, window.width, window.height);
    }

    private static Target other(Target target)
    {
        return target == Target.SLAYER ? Target.SETTINGS : Target.SLAYER;
    }

    private enum Target
    {
        SLAYER(InterfaceID.SlayerRewards.INFINITY, InterfaceID.SlayerRewards.UNIVERSE,
            InterfaceID.SlayerRewards.BORDER, InterfaceID.SlayerRewards.POPUP,
            "slayerRewardsEnabled", "slayerRewardsMode", "slayerRewardsSavedPosition", 488, 325),
        SETTINGS(InterfaceID.Settings.INFINITE, InterfaceID.Settings.UNIVERSE,
            InterfaceID.Settings.FRAME, InterfaceID.Settings.POPUP,
            "settingsEnabled", "settingsMode", "settingsSavedPosition", 512, 600);

        final int rootId, windowId, frameId, popupId, width, height;
        final String enabledKey, modeKey, savedKey;

        Target(int rootId, int windowId, int frameId, int popupId, String enabledKey,
            String modeKey, String savedKey, int width, int height)
        {
            this.rootId = rootId;
            this.windowId = windowId;
            this.frameId = frameId;
            this.popupId = popupId;
            this.enabledKey = enabledKey;
            this.modeKey = modeKey;
            this.savedKey = savedKey;
            this.width = width;
            this.height = height;
        }
    }

    private static final class Window
    {
        final Node window, content, close;

        Window(Node window, Node content, Node close)
        {
            this.window = window;
            this.content = content;
            this.close = close;
        }
    }

    private static final class Windows
    {
        final Fixture base = new Fixture();
        final Map<Target, InterfacePositionMode> modes = new EnumMap<>(Target.class);
        final Map<Target, String> saved = new EnumMap<>(Target.class);
        final Map<Target, Boolean> enabled = new EnumMap<>(Target.class);
        final Map<Target, Window> windows = new EnumMap<>(Target.class);

        Windows()
        {
            for (Target target : Target.values())
            {
                modes.put(target, InterfacePositionMode.ALWAYS_CENTERED);
                saved.put(target, "");
                enabled.put(target, true);
                doAnswer(i -> { saved.put(target, i.getArgument(2).toString()); return null; })
                    .when(base.configManager).setConfiguration(eq(InterfacePositionConfig.GROUP), eq(target.savedKey), any());
                doAnswer(i ->
                {
                    modes.put(target, i.getArgument(2));
                    changed(target.modeKey);
                    return null;
                }).when(base.configManager).setConfiguration(eq(InterfacePositionConfig.GROUP), eq(target.modeKey), any(InterfacePositionMode.class));
            }
            when(base.config.slayerRewardsEnabled()).thenAnswer(i -> enabled.get(Target.SLAYER));
            when(base.config.settingsEnabled()).thenAnswer(i -> enabled.get(Target.SETTINGS));
            when(base.config.slayerRewardsMode()).thenAnswer(i -> modes.get(Target.SLAYER));
            when(base.config.settingsMode()).thenAnswer(i -> modes.get(Target.SETTINGS));
            when(base.config.slayerRewardsSavedPosition()).thenAnswer(i -> saved.get(Target.SLAYER));
            when(base.config.settingsSavedPosition()).thenAnswer(i -> saved.get(Target.SETTINGS));
        }

        void changed(String key)
        {
            ConfigChanged event = new ConfigChanged();
            event.setGroup(InterfacePositionConfig.GROUP);
            event.setKey(key);
            base.plugin.onConfigChanged(event);
        }

        void hideAll()
        {
            base.bank.hidden = true;
            windows.values().forEach(window -> window.window.hidden = true);
        }

        void openBank()
        {
            hideAll();
            base.bank.hidden = false;
        }

        Window open(Target target)
        {
            hideAll();
            Window existing = windows.get(target);
            if (existing != null)
            {
                existing.window.hidden = false;
                return existing;
            }
            Node root = base.node(target.rootId, base.modal, 8, 10, 800, 650);
            root.scrollX = 2;
            root.scrollY = 1;
            root.widthMode = root.heightMode = 1;
            Node window = base.node(target.windowId, root, 12, 14, target.width, target.height);
            Node frame = base.node(target.frameId, window, 0, 0, target.width, target.height);
            Node decoration = base.node(9_100_000, frame, 0, 0, target.width, target.height);
            Node title = base.node(9_100_001, frame, 6, 6, target.width - 12, 24);
            title.type = WidgetType.TEXT;
            title.text = target == Target.SLAYER ? "Slayer Rewards" : "Settings";
            Node close = base.node(target == Target.SETTINGS ? InterfaceID.Settings.CLOSE : 9_100_002,
                target == Target.SETTINGS ? window : frame, target.width - 29, 6, 26, 23);
            close.actions = new String[]{"Close"};
            frame.dynamicChildren = new Widget[12];
            frame.dynamicChildren[0] = decoration.widget;
            frame.dynamicChildren[1] = title.widget;
            if (target == Target.SLAYER) frame.dynamicChildren[11] = close.widget;
            if (target == Target.SETTINGS)
            {
                Node info = base.node(InterfaceID.Settings.TOOLTIP_INSIDE_IF_CLICKZONE, window, 7, 7, 80, 21);
                info.actions = new String[]{"More info"};
                Node declutter = base.node(InterfaceID.Settings.DECLUTTER_BUTTON_CLICKZONE, window, 90, 7, 80, 21);
                declutter.onOp = new Object[]{1};
                window.children = new Widget[]{frame.widget, close.widget, info.widget, declutter.widget};
            }
            else
            {
                window.children = new Widget[]{frame.widget};
            }
            Node content = base.node(9_100_003, window, 40, 70, 32, 32);
            Window result = new Window(window, content, close);
            windows.put(target, result);
            return result;
        }
    }
}
