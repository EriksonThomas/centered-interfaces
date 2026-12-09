package com.centeredinterfaces;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.events.ConfigChanged;
import org.junit.Test;

import static com.centeredinterfaces.InterfacePositionPluginTest.Fixture;
import static com.centeredinterfaces.InterfacePositionPluginTest.Node;
import static com.centeredinterfaces.InterfacePositionPluginTest.mouse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Native group 213 geometry only; opaque key labels never contain PIN digits or account data. */
public class InterfacePositionBankPinTest
{
    @Test
    public void nativeWindowAndEveryControlTranslateTogetherInBothResizableLayouts() throws Exception
    {
        for (int layout : new int[]{161, 164})
        {
            for (int[] canvas : new int[][]{{1280, 800}, {765, 1348}})
            {
                PinFixture f = new PinFixture(layout, canvas[0], canvas[1]);
                Rectangle nativeWindow = f.window.bounds();
                List<Rectangle> nativeControls = new ArrayList<>();
                for (Node control : f.controls)
                {
                    nativeControls.add(control.bounds());
                }
                f.base.start();
                for (int frame = 0; frame < 8; frame++)
                {
                    f.base.frame();
                    Rectangle expected = new Rectangle((canvas[0] - 488) / 2, (canvas[1] - 305) / 2, 488, 305);
                    assertEquals(expected, f.window.bounds());
                    assertEquals(512, f.base.modal.width);
                    assertEquals(334, f.base.modal.height);
                    for (int i = 0; i < f.controls.size(); i++)
                    {
                        Rectangle control = new Rectangle(nativeControls.get(i));
                        control.translate(expected.x - nativeWindow.x, expected.y - nativeWindow.y);
                        assertEquals(control, f.controls.get(i).bounds());
                        assertTrue(f.window.bounds().contains(control));
                        assertEquals(0, f.controls.get(i).revalidations);
                    }
                    assertEquals(0, f.window.revalidations);
                    f.assertKeyLabelsUntouched();
                }
            }
        }
    }

    @Test
    public void normalAndAltClicksOnKeypadExitAndRecoveryControlsPassThrough() throws Exception
    {
        PinFixture f = new PinFixture(164, 1000, 800);
        f.recovery.hidden = false;
        f.base.start();
        f.base.frame();
        for (Node control : f.controls)
        {
            Rectangle bounds = control.bounds();
            int x = bounds.x + bounds.width / 2;
            int y = bounds.y + bounds.height / 2;
            for (int modifiers : new int[]{0, InputEvent.ALT_DOWN_MASK})
            {
                assertFalse(f.base.plugin.drag.mousePressed(mouse(MouseEvent.MOUSE_PRESSED,
                    x, y, modifiers, MouseEvent.BUTTON1)).isConsumed());
                assertFalse(f.base.release(x, y).isConsumed());
                assertFalse(f.base.plugin.drag.mouseClicked(mouse(MouseEvent.MOUSE_CLICKED,
                    x, y, modifiers, MouseEvent.BUTTON1)).isConsumed());
            }
        }
        Point title = f.titlePoint();
        assertFalse(f.base.plugin.drag.mousePressed(mouse(MouseEvent.MOUSE_PRESSED,
            title.x, title.y, 0, MouseEvent.BUTTON1)).isConsumed());
        Rectangle window = f.window.bounds();
        assertFalse("The frame beyond the explicit title is not a drag handle",
            f.base.press(window.x + 440, window.y + 15).isConsumed());
        assertEquals("", f.saved);
        f.assertKeyLabelsUntouched();
    }

    @Test
    public void titleDragSavesOnlyThePinWindowsPositionAndMode() throws Exception
    {
        PinFixture f = new PinFixture(161, 1000, 800);
        f.base.saved = "80,90";
        f.base.start();
        f.base.frame();
        Rectangle original = f.window.bounds();
        Point title = f.titlePoint();
        assertTrue(f.base.press(title.x, title.y).isConsumed());
        assertTrue(f.base.move(title.x + 70, title.y + 40).isConsumed());
        f.base.frame();
        assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.mode);
        assertEquals("", f.saved);
        assertTrue(f.base.release(title.x + 70, title.y + 40).isConsumed());
        f.base.frame();
        Point destination = new Point(original.x + 70, original.y + 40);
        assertEquals(destination, f.window.bounds().getLocation());
        assertEquals(InterfacePositionGeometry.encode(destination), f.saved);
        assertEquals(InterfacePositionMode.ALT_DRAG, f.mode);
        assertEquals("80,90", f.base.saved);
        assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.base.mode);
        f.base.frame();
        assertEquals(destination, f.window.bounds().getLocation());
        verify(f.base.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("savedPosition"), any());
        verify(f.base.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("mode"), any());
    }

    @Test
    public void pinAndBankReopenAtIndependentSavedPositions() throws Exception
    {
        PinFixture f = new PinFixture(164, 1000, 800);
        f.mode = InterfacePositionMode.ALT_DRAG;
        f.saved = "170,210";
        f.base.mode = InterfacePositionMode.ALT_DRAG;
        f.base.saved = "60,90";
        f.base.start();
        for (int repeat = 0; repeat < 2; repeat++)
        {
            f.window.hidden = false;
            f.base.bank.hidden = true;
            f.base.frame();
            assertEquals(new Point(170, 210), f.window.bounds().getLocation());
            f.closePin();
            assertEquals(f.nativeWindow, f.window.bounds());
            f.base.bank.hidden = false;
            f.base.frame();
            assertEquals(new Point(60, 90), f.base.bank.bounds().getLocation());
            f.base.plugin.onWidgetClosed(new WidgetClosed(InterfaceID.BANKMAIN, 0, true));
        }
        assertEquals("170,210", f.saved);
        assertEquals("60,90", f.base.saved);
    }

    @Test
    public void closingPinDuringDragCancelsTheSaveBeforeTheBankOpens() throws Exception
    {
        PinFixture f = new PinFixture(161, 1000, 800);
        f.saved = "170,210";
        f.base.mode = InterfacePositionMode.ALT_DRAG;
        f.base.saved = "60,90";
        f.base.start();
        f.base.frame();
        Point title = f.titlePoint();
        assertTrue(f.base.press(title.x, title.y).isConsumed());
        assertTrue(f.base.move(title.x + 70, title.y + 40).isConsumed());
        f.base.frame();
        f.closePin();
        assertEquals(f.nativeWindow, f.window.bounds());
        f.base.bank.hidden = false;
        f.base.frame();
        assertTrue("The captured release must not become a bank click", f.base.release(title.x + 70, title.y + 40).isConsumed());
        f.base.frame();
        assertEquals(new Point(60, 90), f.base.bank.bounds().getLocation());
        assertEquals("170,210", f.saved);
        assertEquals(InterfacePositionMode.ALWAYS_CENTERED, f.mode);
        verify(f.base.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("bankPinSavedPosition"), any());
        verify(f.base.configManager, never()).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("bankPinMode"), any());
    }

    @Test
    public void disablingPinRestoresNativePlacementAndLeavesItsControlsClickable() throws Exception
    {
        PinFixture f = new PinFixture(164, 765, 1348);
        f.base.start();
        f.base.frame();
        f.enabled = false;
        f.configChanged("bankPinEnabled");
        f.base.frame();
        assertEquals(f.nativeWindow, f.window.bounds());
        Point title = f.titlePoint();
        assertFalse(f.base.press(title.x, title.y).isConsumed());
        f.enabled = true;
        f.configChanged("bankPinEnabled");
        f.base.frame();
        assertEquals(new Point((765 - 488) / 2, (1348 - 305) / 2), f.window.bounds().getLocation());
        f.base.plugin.shutDown();
        f.base.flushClientTasks();
        assertEquals(f.nativeWindow, f.window.bounds());
    }

    @Test
    public void replacingNativeKeyLabelsDoesNotResetThePositionOrInspectTheirText() throws Exception
    {
        PinFixture f = new PinFixture(161, 1000, 800);
        f.mode = InterfacePositionMode.ALT_DRAG;
        f.saved = "170,210";
        f.base.start();
        f.base.frame();
        for (int redraw = 0; redraw < 4; redraw++)
        {
            f.assertKeyLabelsUntouched();
            f.replaceKeyLabels();
            f.base.frame();
            assertEquals(new Rectangle(170, 210, 488, 305), f.window.bounds());
            f.assertKeyLabelsUntouched();
        }
    }

    private static final class PinFixture
    {
        final Fixture base;
        final Node window;
        final Node title;
        final Node recovery;
        final Rectangle nativeWindow;
        final List<Node> keys = new ArrayList<>();
        final List<Node> labels = new ArrayList<>();
        final List<Node> controls = new ArrayList<>();
        boolean enabled = true;
        InterfacePositionMode mode = InterfacePositionMode.ALWAYS_CENTERED;
        String saved = "";

        PinFixture(int layout, int canvasWidth, int canvasHeight)
        {
            base = new Fixture(layout);
            base.resize(canvasWidth, canvasHeight);
            base.bank.hidden = true;
            base.area.x = base.area.originalX = 0;
            base.area.y = base.area.originalY = 0;
            base.area.scrollX = base.area.scrollY = 0;
            base.area.width = base.area.originalWidth = canvasWidth - (layout == 161 ? 250 : 215);
            base.area.height = base.area.originalHeight = canvasHeight - 165;
            base.modal.x = base.modal.originalX = (base.area.width - 512) / 2;
            base.modal.y = base.modal.originalY = (base.area.height - 334) / 2;
            base.modal.width = base.modal.originalWidth = 512;
            base.modal.height = base.modal.originalHeight = 334;
            base.modal.scrollX = base.modal.scrollY = 0;
            window = base.node(InterfaceID.BankpinKeypad.UNIVERSE, base.modal, 12, 20, 488, 305);
            // Native frame script 228 receives flags=1: no top close button and a blank frame title.
            base.node(InterfaceID.BankpinKeypad.FRAME, window, 0, 0, 488, 305);
            title = base.node(InterfaceID.BankpinKeypad.TITLE, window, 8, 9, 402, 20);
            title.type = WidgetType.TEXT;
            title.text = "Bank PIN";
            int[] keyIds = {InterfaceID.BankpinKeypad.A, InterfaceID.BankpinKeypad.B, InterfaceID.BankpinKeypad.C,
                InterfaceID.BankpinKeypad.D, InterfaceID.BankpinKeypad.E, InterfaceID.BankpinKeypad.F,
                InterfaceID.BankpinKeypad.G, InterfaceID.BankpinKeypad.H, InterfaceID.BankpinKeypad.I,
                InterfaceID.BankpinKeypad.J};
            int[][] keyPositions = {{21, 83}, {115, 83}, {209, 83}, {293, 83}, {21, 155},
                {115, 155}, {209, 155}, {21, 227}, {115, 227}, {209, 227}};
            for (int i = 0; i < keyIds.length; i++)
            {
                Node key = base.node(keyIds[i], window, keyPositions[i][0], keyPositions[i][1], 64, 64);
                key.actions = new String[]{"Select"};
                key.onOp = new Object[]{0};
                keys.add(key);
                controls.add(key);
            }
            Node bottom = base.node(InterfaceID.BankpinKeypad.BOTTOMBOX, window, 310, 222, 158, 60);
            Node exit = base.node(InterfaceID.BankpinKeypad.CANCEL, bottom, 0, 5, 158, 25);
            exit.actions = new String[]{"Exit"};
            controls.add(exit);
            recovery = base.node(InterfaceID.BankpinKeypad.FORGOTTEN_CONTAINER, bottom, 0, 0, 158, 60);
            recovery.hidden = true;
            Node forgotten = base.node(InterfaceID.BankpinKeypad.FORGOTTEN, recovery, 0, 30, 158, 25);
            forgotten.actions = new String[]{"Recover"};
            controls.add(forgotten);
            replaceKeyLabels();
            nativeWindow = window.bounds();
            when(base.config.bankPinEnabled()).thenAnswer(i -> enabled);
            when(base.config.bankPinMode()).thenAnswer(i -> mode);
            when(base.config.bankPinSavedPosition()).thenAnswer(i -> saved);
            doAnswer(i -> { saved = i.getArgument(2).toString(); return null; }).when(base.configManager)
                .setConfiguration(eq(InterfacePositionConfig.GROUP), eq("bankPinSavedPosition"), any());
            doAnswer(i ->
            {
                mode = i.getArgument(2);
                configChanged("bankPinMode");
                return null;
            }).when(base.configManager).setConfiguration(eq(InterfacePositionConfig.GROUP), eq("bankPinMode"), any(InterfacePositionMode.class));
        }

        Point titlePoint()
        {
            Rectangle bounds = title.bounds();
            return new Point(bounds.x + 30, bounds.y + 10);
        }

        void closePin()
        {
            window.hidden = true;
            base.plugin.onWidgetClosed(new WidgetClosed(InterfaceID.BankpinKeypad.UNIVERSE >>> 16, 0, true));
        }

        void configChanged(String key)
        {
            ConfigChanged event = new ConfigChanged();
            event.setGroup(InterfacePositionConfig.GROUP);
            event.setKey(key);
            base.plugin.onConfigChanged(event);
        }

        void replaceKeyLabels()
        {
            labels.clear();
            for (Node key : keys)
            {
                Node label = new Node(key.widget.getId(), key, 0, 0, 64, 64);
                label.type = WidgetType.TEXT;
                label.text = "Opaque key label";
                key.dynamicChildren = new Widget[]{label.widget};
                labels.add(label);
            }
        }

        void assertKeyLabelsUntouched()
        {
            for (int i = 0; i < keys.size(); i++)
            {
                assertSame(labels.get(i).widget, keys.get(i).dynamicChildren[0]);
                verify(keys.get(i).widget, never()).getText();
                verify(labels.get(i).widget, never()).getText();
                verify(labels.get(i).widget, never()).setText(anyString());
            }
        }
    }
}
