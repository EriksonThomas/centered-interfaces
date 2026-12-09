package com.eriksonjthomas.interfaceposition;

import java.awt.Canvas;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.List;
import net.runelite.api.widgets.Widget;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

public class InterfacePositionDragTest
{
    private static final Canvas CANVAS = new Canvas();

    @Test
    public void altLeftTitleDragMovesFromTheGrabPointAndConsumesTheEntireGesture()
    {
        InterfacePositionDrag drag = new InterfacePositionDrag();
        InterfacePositionDrag.Snapshot snapshot = snapshot(mock(Widget.class), mock(Widget.class), "profile-a");
        drag.publish(snapshot);
        MouseEvent press = event(MouseEvent.MOUSE_PRESSED, 200, 130, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1);
        assertTrue(drag.mousePressed(press).isConsumed());
        MouseEvent move = event(MouseEvent.MOUSE_DRAGGED, 350, 230, 0, MouseEvent.NOBUTTON);
        assertTrue("A captured gesture stays consumed even after Alt is released", drag.mouseDragged(move).isConsumed());
        InterfacePositionDrag.Update update = drag.poll(snapshot);
        assertNotNull(update);
        assertEquals(new Point(250, 220), update.point);
        assertFalse(update.released);

        MouseEvent release = event(MouseEvent.MOUSE_RELEASED, 350, 230, 0, MouseEvent.BUTTON1);
        assertTrue(drag.mouseReleased(release).isConsumed());
        update = drag.poll(snapshot);
        assertEquals(new Point(250, 220), update.point);
        assertTrue(update.released);
        assertNull(drag.poll(snapshot));
        assertTrue(drag.mouseClicked(event(MouseEvent.MOUSE_CLICKED, 350, 230, 0, MouseEvent.BUTTON1)).isConsumed());
        assertFalse(drag.mouseClicked(event(MouseEvent.MOUSE_CLICKED, 350, 230, 0, MouseEvent.BUTTON1)).isConsumed());
    }

    @Test
    public void ordinaryClicksOtherButtonsModifiersItemsAndTitleControlsDoNotStartDragging()
    {
        int[][] cases = {
            {200, 130, 0, MouseEvent.BUTTON1},
            {200, 130, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON3},
            {200, 130, InputEvent.ALT_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, MouseEvent.BUTTON1},
            {200, 130, InputEvent.ALT_DOWN_MASK | InputEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1},
            {200, 130, InputEvent.ALT_DOWN_MASK | InputEvent.META_DOWN_MASK, MouseEvent.BUTTON1},
            {200, 220, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1},
            {480, 130, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1},
            {110, 130, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1},
            {90, 130, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1}
        };
        for (int[] candidate : cases)
        {
            InterfacePositionDrag drag = new InterfacePositionDrag();
            InterfacePositionDrag.Snapshot snapshot = snapshot(mock(Widget.class), mock(Widget.class), "profile-a");
            drag.publish(snapshot);
            MouseEvent press = event(MouseEvent.MOUSE_PRESSED, candidate[0], candidate[1], candidate[2], candidate[3]);
            assertFalse(drag.mousePressed(press).isConsumed());
            assertFalse(drag.mouseDragged(event(MouseEvent.MOUSE_DRAGGED, 400, 400, 0, MouseEvent.NOBUTTON)).isConsumed());
            assertNull(drag.poll(snapshot));
        }
    }

    @Test
    public void draggingClampsTheWholeBankToItsAvailableArea()
    {
        InterfacePositionDrag drag = new InterfacePositionDrag();
        InterfacePositionDrag.Snapshot snapshot = snapshot(mock(Widget.class), mock(Widget.class), "profile-a");
        drag.publish(snapshot);
        drag.mousePressed(event(MouseEvent.MOUSE_PRESSED, 200, 130, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1));
        drag.mouseDragged(event(MouseEvent.MOUSE_DRAGGED, 2000, 3000, 0, MouseEvent.NOBUTTON));
        assertEquals(new Point(600, 500), drag.poll(snapshot).point);
        drag.mouseDragged(event(MouseEvent.MOUSE_DRAGGED, -200, -300, 0, MouseEvent.NOBUTTON));
        assertEquals(new Point(0, 0), drag.poll(snapshot).point);
    }

    @Test
    public void replacedWidgetsResizedAreasAndProfileChangesInvalidatePendingMovement()
    {
        for (int change = 0; change < 5; change++)
        {
            InterfacePositionDrag drag = new InterfacePositionDrag();
            Widget bank = mock(Widget.class);
            Widget modal = mock(Widget.class);
            InterfacePositionDrag.Snapshot original = snapshot(bank, modal, "profile-a");
            drag.publish(original);
            drag.mousePressed(event(MouseEvent.MOUSE_PRESSED, 200, 130, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1));
            drag.mouseDragged(event(MouseEvent.MOUSE_DRAGGED, 350, 230, 0, MouseEvent.NOBUTTON));
            InterfacePositionDrag.Snapshot changed = new InterfacePositionDrag.Snapshot(
                change == 0 ? mock(Widget.class) : bank,
                change == 1 ? mock(Widget.class) : modal,
                change == 2 ? new Rectangle(0, 0, 800, 600) : original.limits,
                change == 3 ? new Rectangle(100, 120, 450, 300) : original.bounds,
                original.title, original.excluded, change == 4 ? "profile-b" : "profile-a");
            assertNull(drag.poll(changed));
            assertTrue("A cancelled drag must not release a click into the new bank",
                drag.mouseReleased(event(MouseEvent.MOUSE_RELEASED, 350, 230, 0, MouseEvent.BUTTON1)).isConsumed());
            assertTrue(drag.mouseClicked(event(MouseEvent.MOUSE_CLICKED, 350, 230, 0, MouseEvent.BUTTON1)).isConsumed());
            assertNull(drag.poll(changed));
        }
    }

    @Test
    public void cancellationAndCanvasExitKeepTheReleaseFromClickingThrough()
    {
        for (boolean exit : new boolean[]{false, true})
        {
            InterfacePositionDrag drag = new InterfacePositionDrag();
            InterfacePositionDrag.Snapshot snapshot = snapshot(mock(Widget.class), mock(Widget.class), "profile-a");
            drag.publish(snapshot);
            drag.mousePressed(event(MouseEvent.MOUSE_PRESSED, 200, 130, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1));
            if (exit)
            {
                drag.mouseExited(event(MouseEvent.MOUSE_EXITED, -1, -1, 0, MouseEvent.NOBUTTON));
            }
            else
            {
                drag.cancel();
            }
            assertNull(drag.poll(snapshot));
            assertTrue(drag.mouseDragged(event(MouseEvent.MOUSE_DRAGGED, 400, 400, 0, MouseEvent.NOBUTTON)).isConsumed());
            assertTrue(drag.mouseReleased(event(MouseEvent.MOUSE_RELEASED, 400, 400, 0, MouseEvent.BUTTON1)).isConsumed());
            assertTrue(drag.mouseClicked(event(MouseEvent.MOUSE_CLICKED, 400, 400, 0, MouseEvent.BUTTON1)).isConsumed());
        }
    }

    @Test
    public void aNewPressRecoversWhenTheCancelledGesturesReleaseWasLost()
    {
        InterfacePositionDrag drag = new InterfacePositionDrag();
        InterfacePositionDrag.Snapshot snapshot = snapshot(mock(Widget.class), mock(Widget.class), "profile-a");
        drag.publish(snapshot);
        assertTrue(drag.mousePressed(event(MouseEvent.MOUSE_PRESSED, 200, 130, InputEvent.ALT_DOWN_MASK,
            MouseEvent.BUTTON1)).isConsumed());
        drag.cancel();
        // Focus can be lost before the canvas receives the old release.
        drag.publish(snapshot);
        assertTrue(drag.mousePressed(event(MouseEvent.MOUSE_PRESSED, 220, 135, InputEvent.ALT_DOWN_MASK,
            MouseEvent.BUTTON1)).isConsumed());
        assertTrue(drag.mouseReleased(event(MouseEvent.MOUSE_RELEASED, 270, 165, 0,
            MouseEvent.BUTTON1)).isConsumed());
        InterfacePositionDrag.Update update = drag.poll(snapshot);
        assertNotNull(update);
        assertEquals(new Point(150, 150), update.point);
        assertTrue(update.released);
    }

    @Test
    public void resetAndMissingSnapshotsCannotReuseAnOldDrag()
    {
        InterfacePositionDrag drag = new InterfacePositionDrag();
        InterfacePositionDrag.Snapshot snapshot = snapshot(mock(Widget.class), mock(Widget.class), "profile-a");
        assertFalse(drag.mousePressed(event(MouseEvent.MOUSE_PRESSED, 200, 130, InputEvent.ALT_DOWN_MASK,
            MouseEvent.BUTTON1)).isConsumed());
        drag.publish(snapshot);
        drag.mousePressed(event(MouseEvent.MOUSE_PRESSED, 200, 130, InputEvent.ALT_DOWN_MASK, MouseEvent.BUTTON1));
        drag.reset();
        assertNull(drag.poll(snapshot));
        assertFalse(drag.mouseReleased(event(MouseEvent.MOUSE_RELEASED, 350, 230, 0, MouseEvent.BUTTON1)).isConsumed());
    }

    private static InterfacePositionDrag.Snapshot snapshot(Widget bank, Widget modal, String profile)
    {
        return new InterfacePositionDrag.Snapshot(bank, modal, new Rectangle(0, 0, 1000, 800),
            new Rectangle(100, 120, 400, 300), new Rectangle(100, 120, 400, 28),
            List.of(new Rectangle(470, 120, 30, 28), new Rectangle(100, 120, 24, 24)), profile);
    }

    private static MouseEvent event(int type, int x, int y, int modifiers, int button)
    {
        return new MouseEvent(CANVAS, type, 1L, modifiers, x, y, 1, false, button);
    }
}
