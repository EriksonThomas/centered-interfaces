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
import net.runelite.client.events.ProfileChanged;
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
    public void supportedWindowsCenterAcrossCanvasShapesWithoutResizingTheirContent() throws Exception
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
        for (Target target : Target.values())
        {
            if (target != Target.SLAYER && target != Target.SETTINGS)
            {
                f.modes.put(target, InterfacePositionMode.ALT_DRAG);
                f.saved.put(target, (120 + target.ordinal() * 20) + ",150");
            }
        }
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
            for (Target target : Target.values())
            {
                Window window = f.open(target);
                f.base.frame();
                assertEquals(InterfacePositionGeometry.decode(f.saved.get(target)), window.window.bounds().getLocation());
            }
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
            if (target.popupId == -1) continue;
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
            if (target.blockerId == -1) continue;
            Windows f = new Windows();
            Window window = f.open(target);
            Node blocker = f.base.node(target.blockerId, window.window, 20, 50, 200, 180);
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
            for (int id : target.headerControlIds)
            {
                Rectangle button = f.base.widgets.get(id).getBounds();
                assertFalse("Header controls remain native for " + target, f.base.press(button.x + 2, button.y + 2).isConsumed());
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
            Node malformed = f.base.node(target.windowId, f.base.area, 10, 10, 300, 200);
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
            if (target.rootId != target.windowId)
            {
                Node root = window.window.parent;
                root.height = root.originalHeight = 1000;
            }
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

    @Test
    public void switchingSkillContentAndNativeSizeKeepsTheUsersGuidePosition() throws Exception
    {
        Windows f = new Windows();
        f.base.resize(1400, 1200);
        f.base.modal.height = f.base.modal.originalHeight = 1050;
        f.modes.put(Target.SKILL_GUIDE, InterfacePositionMode.ALT_DRAG);
        f.saved.put(Target.SKILL_GUIDE, "300,200");
        Window guide = f.open(Target.SKILL_GUIDE);
        guide.window.parent.height = guide.window.parent.originalHeight = 1000;
        f.base.start();
        for (int[] dimensions : new int[][]{{512, 334}, {620, 650}, {540, 450}})
        {
            guide.window.width = guide.window.originalWidth = dimensions[0];
            guide.window.height = guide.window.originalHeight = dimensions[1];
            guide.window.x = guide.window.originalX = 40;
            guide.window.y = guide.window.originalY = 50;
            guide.title.text = dimensions[0] == 512 ? "Herblore" : "Crafting";
            f.base.frame();
            assertEquals(new Rectangle(300, 200, dimensions[0], dimensions[1]), guide.window.bounds());
            assertEquals(40, guide.window.originalX);
            assertEquals(50, guide.window.originalY);
            assertEquals(dimensions[0], guide.window.originalWidth);
            assertEquals(dimensions[1], guide.window.originalHeight);
            assertEquals("300,200", f.saved.get(Target.SKILL_GUIDE));
            assertEquals(InterfacePositionMode.ALT_DRAG, f.modes.get(Target.SKILL_GUIDE));
        }
        verify(f.base.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("skillGuideSavedPosition"), any());
        verify(f.base.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("skillGuideMode"), any());
    }

    @Test
    public void nativeResizePreviewsKeepTheOwnedTranslationUntilTheNativeGestureFinishes() throws Exception
    {
        for (Target target : new Target[]{Target.SKILL_GUIDE, Target.COLLECTION_LOG})
        {
            Windows f = new Windows();
            f.base.resize(1400, 1200);
            f.base.modal.height = f.base.modal.originalHeight = 1050;
            Window window = f.open(target);
            window.window.parent.height = window.window.parent.originalHeight = 1000;
            int previewId = target == Target.SKILL_GUIDE
                ? InterfaceID.SkillGuideV2.RESIZE_PREVIEW : InterfaceID.Collection.RESIZE_PREVIEW;
            Node preview = f.base.node(previewId, window.window.parent, 12, 14, target.width, target.height);
            preview.hidden = true;
            f.base.start();
            f.base.frame();
            int translatedX = f.base.area.forcedX;
            int translatedY = f.base.area.forcedY;
            Point title = titlePoint(window);
            assertTrue(f.base.press(title.x, title.y).isConsumed());
            f.base.move(title.x + 40, title.y + 20);
            // Native move/resize handlers hide the real window and show a sibling preview.
            preview.hidden = false;
            window.window.hidden = true;
            window.window.width = window.window.originalWidth = 620;
            window.window.height = window.window.originalHeight = 650;
            for (int frame = 0; frame < 3; frame++)
            {
                f.base.frame();
                assertEquals("Do not move the coordinate origin during a native resize", translatedX, f.base.area.forcedX);
                assertEquals(translatedY, f.base.area.forcedY);
                assertEquals(620, window.window.originalWidth);
                assertEquals(650, window.window.originalHeight);
            }
            assertTrue(f.base.release(title.x + 40, title.y + 20).isConsumed());
            f.base.frame();
            assertEquals("", f.saved.get(target));
            assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.modes.get(target));
            assertFalse(f.base.press(title.x, title.y).isConsumed());
            preview.hidden = true;
            window.window.hidden = false;
            f.base.frame();
            assertEquals(centered(f.base, window.window), window.window.bounds());
            assertEquals(620, window.window.originalWidth);
            assertEquals(650, window.window.originalHeight);
        }
    }

    @Test
    public void nativeRootDragHandlesSuspendRecenteringUntilReleased() throws Exception
    {
        for (Target target : new Target[]{Target.SKILL_GUIDE, Target.COLLECTION_LOG})
        {
            Windows f = new Windows();
            Window window = f.open(target);
            Node handle = f.base.node(9_100_200, window.window.parent, 0, 0, target.width, 30);
            f.base.start();
            f.base.frame();
            int translatedX = f.base.area.forcedX;
            int translatedY = f.base.area.forcedY;
            when(f.base.client.getDraggedWidget()).thenReturn(handle.widget);
            window.window.width = window.window.originalWidth = target.width + 30;
            f.base.frame();
            assertEquals(translatedX, f.base.area.forcedX);
            assertEquals(translatedY, f.base.area.forcedY);
            Point title = titlePoint(window);
            assertFalse(f.base.press(title.x, title.y).isConsumed());
            when(f.base.client.getDraggedWidget()).thenReturn(null);
            f.base.frame();
            assertEquals(centered(f.base, window.window), window.window.bounds());
        }
    }

    @Test
    public void geTooltipContentBlocksDragWithoutBlockingAnEmptyNativeHolder() throws Exception
    {
        Windows f = new Windows();
        Window ge = f.open(Target.GRAND_EXCHANGE);
        Node tooltip = f.base.node(InterfaceID.GeOffers.TOOLTIP, ge.window.parent, 0, 0, 1, 1);
        f.base.start();
        f.base.frame();
        Point title = titlePoint(ge);
        assertTrue(f.base.press(title.x, title.y).isConsumed());
        f.base.release(title.x, title.y);
        f.base.frame();
        Node content = f.base.node(9_100_201, tooltip, 0, 0, 100, 40);
        content.type = WidgetType.TEXT;
        content.text = "Offer information";
        tooltip.dynamicChildren = new Widget[]{content.widget};
        f.base.frame();
        assertFalse(f.base.press(title.x, title.y).isConsumed());
    }

    @Test
    public void collectionMenuFrameBlocksDragWhileVisible() throws Exception
    {
        Windows f = new Windows();
        Window collection = f.open(Target.COLLECTION_LOG);
        Node menu = f.base.node(InterfaceID.Collection.BURGER_MENU_FRAME, collection.window, 5, 30, 180, 160);
        menu.hidden = true;
        f.base.start();
        f.base.frame();
        Point title = titlePoint(collection);
        assertTrue(f.base.press(title.x, title.y).isConsumed());
        f.base.release(title.x, title.y);
        f.base.frame();
        menu.hidden = false;
        f.base.frame();
        assertFalse(f.base.press(title.x, title.y).isConsumed());
    }

    @Test
    public void combatTaskMenusDropdownsAndTutorialKeepTheirNativeInput() throws Exception
    {
        for (int id : new int[]{InterfaceID.CaTasks.BURGER_MENU_FRAME,
            InterfaceID.CaTasks.DROPDOWN_CONTAINER, InterfaceID.CaTasks.TUTORIAL_HIGHLIGHT})
        {
            Windows f = new Windows();
            Window tasks = f.open(Target.COMBAT_TASKS);
            Node blocker = f.base.node(id, tasks.window, 5, 30, 180, 160);
            blocker.hidden = true;
            f.base.start();
            f.base.frame();
            Point title = titlePoint(tasks);
            assertTrue(f.base.press(title.x, title.y).isConsumed());
            f.base.release(title.x, title.y);
            f.base.frame();
            blocker.hidden = false;
            f.base.frame();
            assertFalse(f.base.press(title.x, title.y).isConsumed());
            assertEquals(centered(f.base, tasks.window), tasks.window.bounds());
        }
    }

    @Test
    public void geHistoryAndOffersSharePlacementWhileHistoryControlsRemainNative() throws Exception
    {
        Windows f = new Windows();
        f.modes.put(Target.GRAND_EXCHANGE, InterfacePositionMode.ALT_DRAG);
        f.saved.put(Target.GRAND_EXCHANGE, "200,100");
        Window offers = f.open(Target.GRAND_EXCHANGE);
        f.base.start();
        f.base.frame();
        assertEquals(new Point(200, 100), offers.window.bounds().getLocation());
        offers.window.hidden = true;
        Node universe = f.base.node(InterfaceID.GeHistory.UNIVERSE, f.base.modal, 12, 14, 484, 304);
        Node frame = f.base.node(InterfaceID.GeHistory.FRAME, universe, 0, 0, 484, 304);
        Node title = f.base.node(9_100_300, frame, 6, 6, 472, 24);
        title.type = WidgetType.TEXT;
        title.text = "Grand Exchange History";
        Node close = f.base.node(9_100_301, frame, 455, 6, 26, 23);
        close.actions = new String[]{"Close"};
        frame.dynamicChildren = new Widget[12];
        frame.dynamicChildren[1] = title.widget;
        frame.dynamicChildren[11] = close.widget;
        Node exchange = f.base.node(InterfaceID.GeHistory.EXCHANGE, universe, 7, 7, 80, 20);
        exchange.actions = new String[]{"Exchange"};
        Node list = f.base.node(InterfaceID.GeHistory.LIST, universe, 40, 70, 32, 32);
        universe.children = new Widget[]{frame.widget, exchange.widget, list.widget};
        Window history = new Window(universe, list, close, title);
        f.base.frame();
        assertEquals(new Rectangle(200, 100, 484, 304), history.window.bounds());
        Rectangle button = exchange.bounds();
        assertFalse(f.base.press(button.x + 2, button.y + 2).isConsumed());
        Point header = titlePoint(history);
        assertTrue(f.base.press(header.x, header.y).isConsumed());
        assertTrue(f.base.release(header.x + 50, header.y + 20).isConsumed());
        f.base.frame();
        assertEquals(new Rectangle(250, 120, 484, 304), history.window.bounds());
        assertEquals("250,120", f.saved.get(Target.GRAND_EXCHANGE));
        assertEquals(InterfacePositionMode.ALT_DRAG, f.modes.get(Target.GRAND_EXCHANGE));
        assertEquals(new Rectangle(290, 190, 32, 32), list.bounds());
        assertEquals(484, universe.originalWidth);
        assertEquals(304, universe.originalHeight);
        assertEquals(0, universe.revalidations);
        history.window.hidden = true;
        f.open(Target.GRAND_EXCHANGE);
        f.base.frame();
        assertEquals(new Point(250, 120), offers.window.bounds().getLocation());
        assertEquals("", f.base.saved);
    }

    @Test
    public void enablingDuringANativePreviewDoesNotAcquireOrMoveItsForeground() throws Exception
    {
        for (Target target : new Target[]{Target.SKILL_GUIDE, Target.COLLECTION_LOG})
        {
            Windows f = new Windows();
            Window window = f.open(target);
            Rectangle nativeBounds = window.window.bounds();
            Node preview = nativePreview(f, target, window);
            window.window.hidden = true;
            f.base.start();
            f.base.frame();
            assertEquals(-1, f.base.area.forcedX);
            assertEquals(-1, f.base.area.forcedY);
            assertEquals(nativeBounds, window.window.bounds());
            assertEquals(0, f.base.area.revalidations);
            preview.hidden = true;
            window.window.hidden = false;
            f.base.frame();
            assertEquals(centered(f.base, window.window), window.window.bounds());
        }
    }

    @Test
    public void laterOwnersArePreservedDuringAndAfterNativePreview() throws Exception
    {
        for (Target target : new Target[]{Target.SKILL_GUIDE, Target.COLLECTION_LOG})
        {
            Windows f = new Windows();
            Window window = f.open(target);
            f.base.start();
            f.base.frame();
            Node preview = nativePreview(f, target, window);
            window.window.hidden = true;
            f.base.frame();
            f.base.area.widget.setForcedPosition(333, 222);
            f.base.frame();
            assertEquals(333, f.base.area.forcedX);
            assertEquals(222, f.base.area.forcedY);
            preview.hidden = true;
            window.window.hidden = false;
            f.base.frame();
            assertEquals("Finishing a native resize does not reclaim another owner's coordinates", 333, f.base.area.forcedX);
            assertEquals(222, f.base.area.forcedY);
            f.base.plugin.shutDown();
            f.base.flushClientTasks();
            assertEquals(333, f.base.area.forcedX);
            assertEquals(222, f.base.area.forcedY);
        }
    }

    @Test
    public void disablingProfileSwitchingAndClosingReleaseOwnedCoordinatesDuringPreview() throws Exception
    {
        for (Target target : new Target[]{Target.SKILL_GUIDE, Target.COLLECTION_LOG})
        {
            for (int change = 0; change < 4; change++)
            {
                Windows f = new Windows();
                Window window = f.open(target);
                Rectangle nativeBounds = window.window.bounds();
                f.base.start();
                f.base.frame();
                nativePreview(f, target, window);
                window.window.hidden = true;
                f.base.frame();
                if (change == 0)
                {
                    f.enabled.put(target, false);
                    f.changed(target.enabledKey);
                }
                else if (change == 1)
                {
                    f.base.plugin.onProfileChanged(new ProfileChanged());
                }
                else if (change == 2)
                {
                    f.base.plugin.onWidgetClosed(new WidgetClosed(target.rootId >>> 16, 0, true));
                }
                else
                {
                    f.base.plugin.shutDown();
                    f.base.flushClientTasks();
                }
                f.base.frame();
                assertEquals(-1, f.base.area.forcedX);
                assertEquals(-1, f.base.area.forcedY);
                assertEquals(nativeBounds, window.window.bounds());
                assertEquals("", f.saved.get(target));
            }
        }
    }

    @Test
    public void replacingAnInterfaceDuringPreviewReleasesTheOldTranslationWithoutAcquiringTheNewOne() throws Exception
    {
        for (Target target : new Target[]{Target.SKILL_GUIDE, Target.COLLECTION_LOG})
        {
            Windows f = new Windows();
            Window old = f.open(target);
            f.base.start();
            f.base.frame();
            nativePreview(f, target, old);
            old.window.hidden = true;
            f.base.frame();
            f.windows.remove(target);
            Window replacement = f.open(target);
            Node preview = nativePreview(f, target, replacement);
            replacement.window.hidden = true;
            Rectangle nativeBounds = replacement.window.bounds();
            nativeBounds.translate(f.base.area.originalX - f.base.area.x, f.base.area.originalY - f.base.area.y);
            f.base.frame();
            assertEquals(-1, f.base.area.forcedX);
            assertEquals(-1, f.base.area.forcedY);
            assertEquals(nativeBounds, replacement.window.bounds());
            assertEquals(0, old.window.revalidations);
            assertEquals(0, replacement.window.revalidations);
            preview.hidden = true;
            replacement.window.hidden = false;
            f.base.frame();
            assertEquals(centered(f.base, replacement.window), replacement.window.bounds());
        }
    }

    @Test
    public void floatingSettingsAndSkillGuidesCenterInBothResizableLayouts() throws Exception
    {
        for (int group : new int[]{161, 164})
        {
            for (Target target : new Target[]{Target.SETTINGS, Target.SKILL_GUIDE})
            {
                Windows f = new Windows(group);
                Window window = floatingWindow(f, target);
                Rectangle nativeBounds = window.window.bounds();
                int originalX = window.window.originalX;
                int originalY = window.window.originalY;
                f.base.start();
                for (int frame = 0; frame < 5; frame++)
                {
                    f.base.frame();
                    assertEquals("Floating windows use the full logical canvas", centered(f.base, window.window), window.window.bounds());
                    assertEquals(800, window.window.height);
                    assertEquals(originalX, window.window.originalX);
                    assertEquals(originalY, window.window.originalY);
                    assertEquals(new Rectangle(window.window.bounds().x + 40, window.window.bounds().y + 70, 32, 32), window.content.bounds());
                }
                Point title = titlePoint(window);
                assertTrue("Alt-drag remains available on a floating interface", f.base.press(title.x, title.y).isConsumed());
                f.base.release(title.x, title.y);
                f.base.plugin.shutDown();
                f.base.flushClientTasks();
                assertEquals(nativeBounds, window.window.bounds());
            }
        }
    }

    @Test
    public void anotherActiveForegroundBranchPreventsMovingAFloatingInterface() throws Exception
    {
        for (int group : new int[]{161, 164})
        {
            for (int sibling : new int[]{16, 17})
            {
                Windows f = new Windows(group);
                Window window = floatingWindow(f, Target.SETTINGS);
                Rectangle nativeBounds = window.window.bounds();
                Node other = f.base.node((group << 16) | sibling, f.base.area, 0, 0, 512, 334);
                Node message = f.base.node(9_100_500, other, 10, 10, 100, 30);
                message.type = WidgetType.TEXT;
                message.text = "Another interface";
                other.dynamicChildren = new Widget[]{message.widget};
                f.base.start();
                f.base.frame();
                assertEquals("A sibling modal must not move indirectly", nativeBounds, window.window.bounds());
                assertEquals(-1, f.base.area.forcedX);
                message.hidden = true;
                f.base.frame();
                assertEquals("An empty sibling holder is harmless", centered(f.base, window.window), window.window.bounds());
            }
        }
    }

    @Test
    public void knownMainCrmBranchCanPositionAnAllowlistedWindow() throws Exception
    {
        for (int group : new int[]{161, 164})
        {
            Windows f = new Windows(group);
            Node holder = f.base.node((group << 16) | 17, f.base.area, 0, 0, 512, 334);
            f.base.modal = holder;
            Window tasks = f.open(Target.COMBAT_TASKS);
            Node root = tasks.window.parent;
            root.x = root.originalX = root.y = root.originalY = 0;
            root.scrollX = root.scrollY = 0;
            root.width = root.originalWidth = 512;
            root.height = root.originalHeight = 334;
            tasks.window.x = tasks.window.originalX = 16;
            tasks.window.y = tasks.window.originalY = 10;
            holder.children = new Widget[]{root.widget};
            root.children = new Widget[]{tasks.window.widget};
            f.base.start();
            f.base.frame();
            assertEquals(centered(f.base, tasks.window), tasks.window.bounds());
            assertEquals(16, tasks.window.originalX);
            assertEquals(10, tasks.window.originalY);
            assertEquals(480, tasks.window.width);
            assertEquals(314, tasks.window.height);
        }
    }

    @Test
    public void unknownForegroundSlotsRemainUntouchedEvenForAnAllowlistedWindow() throws Exception
    {
        for (int group : new int[]{161, 164})
        {
            Windows f = new Windows(group);
            f.base.modal = f.base.node((group << 16) | 95, f.base.area, 0, 0, 900, 700);
            Window window = f.open(Target.SETTINGS);
            Rectangle nativeBounds = window.window.bounds();
            f.base.start();
            f.base.frame();
            assertEquals(nativeBounds, window.window.bounds());
            assertEquals(-1, f.base.area.forcedX);
            assertEquals(-1, f.base.area.forcedY);
        }
    }

    private static Window floatingWindow(Windows f, Target target)
    {
        f.base.resize(1000, 1200);
        Node floating = f.base.node((f.base.layoutGroup << 16) | 18, f.base.area, 0, 0, f.base.area.width, f.base.area.height);
        floating.widthMode = floating.heightMode = 1;
        f.base.modal = floating;
        Window window = f.open(target);
        Node root = window.window.parent;
        root.height = root.originalHeight = 1000;
        window.window.width = window.window.originalWidth = target == Target.SKILL_GUIDE ? 620 : 512;
        window.window.height = window.window.originalHeight = 800;
        window.title.parent.width = window.title.parent.originalWidth = window.window.width;
        window.title.parent.height = window.title.parent.originalHeight = 800;
        window.title.width = window.title.originalWidth = window.window.width - 12;
        window.close.x = window.close.originalX = window.window.width - 29;
        // Populate the active branch: it must be excluded from shared-sibling conflict detection.
        floating.children = new Widget[]{root.widget};
        root.children = new Widget[]{window.window.widget};
        return window;
    }

    private static Node nativePreview(Windows f, Target target, Window window)
    {
        int id = target == Target.SKILL_GUIDE ? InterfaceID.SkillGuideV2.RESIZE_PREVIEW : InterfaceID.Collection.RESIZE_PREVIEW;
        return f.base.node(id, window.window.parent, 12, 14, window.window.width, window.window.height);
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
        Target[] targets = Target.values();
        return targets[(target.ordinal() + 1) % targets.length];
    }

    private enum Target
    {
        SLAYER(InterfaceID.SlayerRewards.INFINITY, InterfaceID.SlayerRewards.UNIVERSE,
            InterfaceID.SlayerRewards.BORDER, InterfaceID.SlayerRewards.POPUP, InterfaceID.SlayerRewards.CONFIRM,
            -1, "slayerRewards", 488, 325),
        SETTINGS(InterfaceID.Settings.INFINITE, InterfaceID.Settings.UNIVERSE,
            InterfaceID.Settings.FRAME, InterfaceID.Settings.POPUP, InterfaceID.Settings.DROPDOWN_CONTAINER,
            InterfaceID.Settings.CLOSE, "settings", 512, 600,
            InterfaceID.Settings.TOOLTIP_INSIDE_IF_CLICKZONE, InterfaceID.Settings.DECLUTTER_BUTTON_CLICKZONE),
        SKILL_GUIDE(InterfaceID.SkillGuideV2.INFINITY, InterfaceID.SkillGuideV2.UNIVERSE,
            InterfaceID.SkillGuideV2.FRAME, -1, -1, InterfaceID.SkillGuideV2.CLOSE,
            "skillGuide", 512, 334),
        SHOP(InterfaceID.Shopmain.UNIVERSE, InterfaceID.Shopmain.UNIVERSE,
            InterfaceID.Shopmain.FRAME, -1, -1, -1, "shop", 488, 300),
        DEPOSIT_BOX(InterfaceID.BankDepositbox.UNIVERSE, InterfaceID.BankDepositbox.UNIVERSE,
            InterfaceID.BankDepositbox.FRAME, InterfaceID.BankDepositbox.POPUP, InterfaceID.BankDepositbox.MENU_CONTAINER,
            -1, "depositBox", 425, 311, InterfaceID.BankDepositbox.MENU_BUTTON),
        GRAND_EXCHANGE(InterfaceID.GeOffers.UNIVERSE, InterfaceID.GeOffers.CONTENTS,
            InterfaceID.GeOffers.FRAME, InterfaceID.GeOffers.POPUP, -1, -1,
            "grandExchange", 484, 304, InterfaceID.GeOffers.HISTORY),
        COLLECTION_LOG(InterfaceID.Collection.INFINITY, InterfaceID.Collection.UNIVERSE,
            InterfaceID.Collection.FRAME, -1,
            InterfaceID.Collection.BURGER_MENU_OVERLAY, InterfaceID.Collection.CLOSE,
            "collectionLog", 500, 314, InterfaceID.Collection.BURGER_BTN_MENU,
            InterfaceID.Collection.SEARCH_TOGGLE_CLICKZONE, InterfaceID.Collection.SEARCH_BUTTON, InterfaceID.Collection.SEARCH_TOGGLE),
        COMBAT_TASKS(InterfaceID.CaTasks.INFINITY, InterfaceID.CaTasks.UNIVERSE,
            InterfaceID.CaTasks.FRAME, InterfaceID.CaTasks.TOOLTIP,
            InterfaceID.CaTasks.BURGER_MENU_OVERLAY, -1, "combatTasks", 480, 314,
            InterfaceID.CaTasks.BURGER_BTN_MENU);

        final int rootId, windowId, frameId, popupId, blockerId, closeId, width, height;
        final int[] headerControlIds;
        final String enabledKey, modeKey, savedKey;

        Target(int rootId, int windowId, int frameId, int popupId, int blockerId,
            int closeId, String prefix, int width, int height, int... headerControlIds)
        {
            this.rootId = rootId;
            this.windowId = windowId;
            this.frameId = frameId;
            this.popupId = popupId;
            this.blockerId = blockerId;
            this.closeId = closeId;
            this.enabledKey = prefix + "Enabled";
            this.modeKey = prefix + "Mode";
            this.savedKey = prefix + "SavedPosition";
            this.width = width;
            this.height = height;
            this.headerControlIds = headerControlIds;
        }
    }

    private static final class Window
    {
        final Node window, content, close, title;

        Window(Node window, Node content, Node close, Node title)
        {
            this.window = window;
            this.content = content;
            this.close = close;
            this.title = title;
        }
    }

    private static final class Windows
    {
        final Fixture base;
        final Map<Target, InterfacePositionMode> modes = new EnumMap<>(Target.class);
        final Map<Target, String> saved = new EnumMap<>(Target.class);
        final Map<Target, Boolean> enabled = new EnumMap<>(Target.class);
        final Map<Target, Window> windows = new EnumMap<>(Target.class);

        Windows()
        {
            this(161);
        }

        Windows(int layoutGroup)
        {
            base = new Fixture(layoutGroup);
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
            when(base.config.skillGuideEnabled()).thenAnswer(i -> enabled.get(Target.SKILL_GUIDE));
            when(base.config.skillGuideMode()).thenAnswer(i -> modes.get(Target.SKILL_GUIDE));
            when(base.config.skillGuideSavedPosition()).thenAnswer(i -> saved.get(Target.SKILL_GUIDE));
            when(base.config.shopEnabled()).thenAnswer(i -> enabled.get(Target.SHOP));
            when(base.config.shopMode()).thenAnswer(i -> modes.get(Target.SHOP));
            when(base.config.shopSavedPosition()).thenAnswer(i -> saved.get(Target.SHOP));
            when(base.config.depositBoxEnabled()).thenAnswer(i -> enabled.get(Target.DEPOSIT_BOX));
            when(base.config.depositBoxMode()).thenAnswer(i -> modes.get(Target.DEPOSIT_BOX));
            when(base.config.depositBoxSavedPosition()).thenAnswer(i -> saved.get(Target.DEPOSIT_BOX));
            when(base.config.grandExchangeEnabled()).thenAnswer(i -> enabled.get(Target.GRAND_EXCHANGE));
            when(base.config.grandExchangeMode()).thenAnswer(i -> modes.get(Target.GRAND_EXCHANGE));
            when(base.config.grandExchangeSavedPosition()).thenAnswer(i -> saved.get(Target.GRAND_EXCHANGE));
            when(base.config.collectionLogEnabled()).thenAnswer(i -> enabled.get(Target.COLLECTION_LOG));
            when(base.config.collectionLogMode()).thenAnswer(i -> modes.get(Target.COLLECTION_LOG));
            when(base.config.collectionLogSavedPosition()).thenAnswer(i -> saved.get(Target.COLLECTION_LOG));
            when(base.config.combatTasksEnabled()).thenAnswer(i -> enabled.get(Target.COMBAT_TASKS));
            when(base.config.combatTasksMode()).thenAnswer(i -> modes.get(Target.COMBAT_TASKS));
            when(base.config.combatTasksSavedPosition()).thenAnswer(i -> saved.get(Target.COMBAT_TASKS));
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
            Node window;
            if (target.rootId == target.windowId)
            {
                window = base.node(target.windowId, base.modal, 12, 14, target.width, target.height);
            }
            else
            {
                Node root = base.node(target.rootId, base.modal, 8, 10, 800, 650);
                root.scrollX = 2;
                root.scrollY = 1;
                root.widthMode = root.heightMode = 1;
                window = base.node(target.windowId, root, 12, 14, target.width, target.height);
            }
            Node frame = base.node(target.frameId, window, 0, 0, target.width, target.height);
            Node decoration = base.node(9_100_000, frame, 0, 0, target.width, target.height);
            Node title = base.node(9_100_001, frame, 6, 6, target.width - 12, 24);
            title.type = WidgetType.TEXT;
            title.text = target.toString();
            Node close = base.node(target.closeId == -1 ? 9_100_002 : target.closeId,
                target.closeId == -1 ? frame : window, target.width - 29, 6, 26, 23);
            close.actions = new String[]{"Close"};
            frame.dynamicChildren = new Widget[12];
            frame.dynamicChildren[0] = decoration.widget;
            frame.dynamicChildren[1] = title.widget;
            if (target.closeId == -1) frame.dynamicChildren[11] = close.widget;
            Widget[] children = new Widget[2 + target.headerControlIds.length];
            children[0] = frame.widget;
            children[1] = close.widget;
            for (int index = 0; index < target.headerControlIds.length; index++)
            {
                Node control = base.node(target.headerControlIds[index], window, 7 + index * 45, 7, 40, 21);
                control.actions = new String[]{"Open"};
                control.onOp = new Object[]{1};
                children[index + 2] = control.widget;
            }
            window.children = children;
            Node content = base.node(9_100_003, window, 40, 70, 32, 32);
            Window result = new Window(window, content, close, title);
            windows.put(target, result);
            return result;
        }
    }
}
