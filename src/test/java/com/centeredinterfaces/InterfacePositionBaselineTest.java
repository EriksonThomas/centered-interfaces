package com.centeredinterfaces;

import java.awt.Rectangle;
import org.junit.Test;

import static com.centeredinterfaces.InterfacePositionPluginTest.Fixture;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Effective holder placement may differ from its original native position inputs. */
public class InterfacePositionBaselineTest
{
    @Test
    public void existingVerticalPlacementAllowsCenteringAndTitleDraggingInBothLayouts() throws Exception
    {
        for (int layout : new int[]{161, 164})
        {
            Fixture f = offsetFixture(layout);
            Rectangle baseline = f.bank.bounds();
            f.start();
            f.frame();
            assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
            assertTrue(f.press(340, 262).isConsumed());
            assertTrue(f.move(410, 302).isConsumed());
            f.frame();
            assertTrue(f.release(410, 302).isConsumed());
            f.frame();
            f.frame();
            assertEquals(new Rectangle(370, 290, 400, 300), f.bank.bounds());
            assertEquals("370,290", f.saved);
            assertEquals(InterfacePositionMode.ALT_DRAG, f.mode);
            assertNativeInputsUnchanged(f);

            f.plugin.shutDown();
            f.flushClientTasks();
            assertEquals(baseline, f.bank.bounds());
            assertEquals(0, f.area.x);
            assertEquals(12, f.area.y);
            assertNativeInputsUnchanged(f);
        }
    }

    @Test
    public void repeatedDisableAndEnableRestoresTheSameEffectiveBaseline() throws Exception
    {
        for (int layout : new int[]{161, 164})
        {
            Fixture f = offsetFixture(layout);
            Rectangle baseline = f.bank.bounds();
            for (int repeat = 0; repeat < 5; repeat++)
            {
                f.start();
                for (int frame = 0; frame < 4; frame++)
                {
                    f.frame();
                    assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
                }
                f.plugin.shutDown();
                f.flushClientTasks();
                assertEquals(baseline, f.bank.bounds());
                assertEquals(0, f.area.x);
                assertEquals(12, f.area.y);
                assertNativeInputsUnchanged(f);
            }
        }
    }

    @Test
    public void refreshingTheCapturedBaselineBetweenFramesDoesNotDisablePositioning() throws Exception
    {
        for (int layout : new int[]{161, 164})
        {
            Fixture f = offsetFixture(layout);
            Rectangle baseline = f.bank.bounds();
            f.start();
            f.frame();
            for (int refresh = 0; refresh < 5; refresh++)
            {
                f.area.widget.setForcedPosition(0, 12);
                f.area.widget.revalidate();
                f.frame();
                assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
                assertNativeInputsUnchanged(f);
            }
            f.plugin.shutDown();
            f.flushClientTasks();
            assertEquals(baseline, f.bank.bounds());
        }
    }

    @Test
    public void nativeRelayoutResettingOnlyANegativeForcedAxisDoesNotDisablePositioning() throws Exception
    {
        for (int layout : new int[]{161, 164})
        {
            for (int[] target : new int[][]{{50, 250}, {300, 50}})
            {
                Fixture f = offsetFixture(layout);
                Rectangle baseline = f.bank.bounds();
                Rectangle expected = new Rectangle(target[0], target[1], 400, 300);
                f.mode = InterfacePositionMode.ALT_DRAG;
                f.saved = target[0] + "," + target[1];
                f.start();
                f.frame();
                assertEquals(expected, f.bank.bounds());
                for (int refresh = 0; refresh < 5; refresh++)
                {
                    int translatedX = f.area.x;
                    int translatedY = f.area.y;
                    assertTrue("Exactly one forced axis is negative", (translatedX < 0) != (translatedY < 0));
                    // Native revalidation reapplies nonnegative forced axes only. The other axis
                    // returns to its native input while the positive translation remains in place.
                    f.area.widget.revalidate();
                    assertEquals(translatedX < 0 ? f.area.originalX : translatedX, f.area.x);
                    assertEquals(translatedY < 0 ? f.area.originalY : translatedY, f.area.y);
                    f.frame();
                    assertEquals(expected, f.bank.bounds());
                    assertNativeInputsUnchanged(f);
                }
                f.plugin.shutDown();
                f.flushClientTasks();
                assertEquals(baseline, f.bank.bounds());
            }
        }
    }

    @Test
    public void nativeInputChangesRemainNativeWhileAnExistingOffsetIsRestored() throws Exception
    {
        for (int layout : new int[]{161, 164})
        {
            Fixture f = offsetFixture(layout);
            Rectangle baseline = f.bank.bounds();
            f.start();
            f.frame();
            f.area.originalX = 8;
            f.area.originalY = 20;
            f.area.widget.revalidate();
            f.frame();
            assertEquals(new Rectangle(300, 250, 400, 300), f.bank.bounds());
            assertEquals(8, f.area.originalX);
            assertEquals(20, f.area.originalY);

            f.plugin.shutDown();
            f.flushClientTasks();
            baseline.translate(8, 0);
            assertEquals(baseline, f.bank.bounds());
            assertEquals(8, f.area.x);
            assertEquals(12, f.area.y);
            assertEquals(8, f.area.originalX);
            assertEquals(20, f.area.originalY);
        }
    }

    @Test
    public void aDifferentLaterOwnerIsPreservedUntilAnExplicitReenable() throws Exception
    {
        for (int layout : new int[]{161, 164})
        {
            Fixture f = offsetFixture(layout);
            f.start();
            f.frame();
            f.area.widget.setForcedPosition(333, 222);
            f.area.widget.revalidate();
            Rectangle laterPosition = f.bank.bounds();
            assertTrue(new Rectangle(0, 0, f.canvasWidth, f.canvasHeight).contains(laterPosition));
            for (int frame = 0; frame < 4; frame++)
            {
                f.frame();
                assertEquals(laterPosition, f.bank.bounds());
                assertEquals(333, f.area.x);
                assertEquals(222, f.area.y);
            }
            f.plugin.shutDown();
            f.flushClientTasks();
            assertEquals(laterPosition, f.bank.bounds());

            f.start();
            f.frame();
            assertEquals("An explicit reenable captures the current effective baseline",
                new Rectangle(300, 250, 400, 300), f.bank.bounds());
            f.plugin.shutDown();
            f.flushClientTasks();
            assertEquals(laterPosition, f.bank.bounds());
            assertEquals(333, f.area.x);
            assertEquals(222, f.area.y);
            assertNativeInputsUnchanged(f);
        }
    }

    private static Fixture offsetFixture(int layout)
    {
        Fixture f = new Fixture(layout);
        f.area.originalX = 0;
        f.area.originalY = 0;
        f.area.widget.setForcedPosition(0, 12);
        f.area.widget.revalidate();
        return f;
    }

    private static void assertNativeInputsUnchanged(Fixture f)
    {
        assertEquals(0, f.area.originalX);
        assertEquals(0, f.area.originalY);
        assertEquals(960, f.area.originalWidth);
        assertEquals(740, f.area.originalHeight);
        assertEquals(960, f.area.width);
        assertEquals(740, f.area.height);
        assertEquals(100, f.modal.originalX);
        assertEquals(80, f.modal.originalY);
        assertEquals(900, f.modal.width);
        assertEquals(700, f.modal.height);
        assertEquals(12, f.bank.originalX);
        assertEquals(14, f.bank.originalY);
        assertEquals(400, f.bank.width);
        assertEquals(300, f.bank.height);
    }
}
