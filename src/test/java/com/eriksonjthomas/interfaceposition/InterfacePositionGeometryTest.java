package com.eriksonjthomas.interfaceposition;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import net.runelite.api.widgets.Widget;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class InterfacePositionGeometryTest
{
    @Test
    public void centeringUsesTheCanvasThenRespectsTheAvailableWidgetArea()
    {
        Dimension bank = new Dimension(400, 300);
        assertEquals(new Point(300, 250), InterfacePositionGeometry.centered(
            new Rectangle(10, 20, 950, 700), bank, new Dimension(1000, 800)));
        assertEquals(new Point(500, 250), InterfacePositionGeometry.centered(
            new Rectangle(500, 20, 450, 700), bank, new Dimension(1000, 800)));
        assertEquals(new Point(120, 130), InterfacePositionGeometry.centered(
            new Rectangle(120, 130, 300, 250), bank, new Dimension(1000, 800)));
    }

    @Test
    public void manualPositionsClampBothAxesAndAnOversizedBankRemainsReachable()
    {
        Rectangle limits = new Rectangle(20, 30, 900, 700);
        Dimension bank = new Dimension(300, 200);
        assertEquals(new Point(20, 530), InterfacePositionGeometry.clamp(new Point(-100, 2000), limits, bank));
        assertEquals(new Point(620, 30), InterfacePositionGeometry.clamp(new Point(9999, -100), limits, bank));
        assertEquals(new Point(123, 234), InterfacePositionGeometry.clamp(new Point(123, 234), limits, bank));
        assertEquals(new Point(20, 30), InterfacePositionGeometry.clamp(new Point(500, 500), limits,
            new Dimension(1000, 800)));
    }

    @Test
    public void windowResizeDoesNotDestroyTheSavedManualPosition()
    {
        Point saved = new Point(700, 500);
        Dimension bank = new Dimension(400, 300);
        assertEquals(saved, InterfacePositionGeometry.clamp(saved, new Rectangle(0, 0, 1200, 900), bank));
        assertEquals(new Point(400, 300), InterfacePositionGeometry.clamp(saved, new Rectangle(0, 0, 800, 600), bank));
        assertEquals(new Point(700, 500), saved);
        assertEquals(saved, InterfacePositionGeometry.clamp(saved, new Rectangle(0, 0, 1200, 900), bank));
        assertEquals(new Point(400, 300), InterfacePositionGeometry.centered(
            new Rectangle(0, 0, 1200, 900), bank, new Dimension(1200, 900)));
        assertEquals(new Point(200, 150), InterfacePositionGeometry.centered(
            new Rectangle(0, 0, 800, 600), bank, new Dimension(800, 600)));
    }

    @Test
    public void widgetBoundsIncludeNestedParentOffsetsAndScroll()
    {
        Widget root = widget(null, 10, 20, 1000, 800, 7, 9);
        Widget container = widget(root, 100, 80, 600, 500, 11, 13);
        Widget bank = widget(container, 30, 40, 488, 400, 0, 0);
        assertEquals(new Rectangle(122, 118, 488, 400), InterfacePositionGeometry.bounds(bank));
    }

    @Test
    public void resetSentinelUsesAnAdjacentVisiblePixelOrDeclinesAnImpossibleTranslation()
    {
        Dimension canvas = new Dimension(1000, 800);
        Dimension bank = new Dimension(400, 300);
        assertEquals(new Point(-2, 0), InterfacePositionGeometry.safeForcedPosition(
            new Point(-1, -1), new Point(20, 0), canvas, bank));
        assertNull(InterfacePositionGeometry.safeForcedPosition(new Point(-1, 0), new Point(0, 0), bank, bank));
        assertNull(InterfacePositionGeometry.safeForcedPosition(
            new Point(Short.MAX_VALUE + 1, 0), new Point(20, 20), canvas, bank));
        assertNull(InterfacePositionGeometry.safeForcedPosition(
            new Point(0, Short.MIN_VALUE - 1), new Point(20, 20), canvas, bank));
    }

    @Test
    public void savedPositionsRoundTripAndMalformedValuesAreIgnored()
    {
        for (Point point : new Point[]{new Point(0, 0), new Point(321, 456), new Point(-20, 25)})
        {
            assertEquals(point, InterfacePositionGeometry.decode(InterfacePositionGeometry.encode(point)));
        }
        for (String invalid : new String[]{null, "", "bad", "10", "10,20,30", "1.5,20", "2147483648,1"})
        {
            assertNull("Invalid saved position: " + invalid, InterfacePositionGeometry.decode(invalid));
        }
    }

    private static Widget widget(Widget parent, int x, int y, int width, int height, int scrollX, int scrollY)
    {
        Widget widget = mock(Widget.class);
        when(widget.getParent()).thenReturn(parent);
        when(widget.getRelativeX()).thenReturn(x);
        when(widget.getRelativeY()).thenReturn(y);
        when(widget.getWidth()).thenReturn(width);
        when(widget.getHeight()).thenReturn(height);
        when(widget.getScrollX()).thenReturn(scrollX);
        when(widget.getScrollY()).thenReturn(scrollY);
        return widget;
    }
}
