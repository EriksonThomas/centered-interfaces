package com.centeredinterfaces;

import java.awt.Point;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;

/** Owns only one temporary foreground-container translation, never native size or position inputs. */
final class InterfaceAreaPosition
{
    final Widget widget;
    private final Point baseline;
    private final boolean restorableBaseline;
    private Point applied;

    InterfaceAreaPosition(Widget widget)
    {
        this.widget = widget;
        // A holder can already have an effective offset when we acquire it. Preserve that
        // placement instead of requiring it to equal the native original coordinates.
        // There is no forced-position getter: axes at their original position remain native.
        baseline = new Point(
            widget.getRelativeX() == widget.getOriginalX() ? -1 : widget.getRelativeX(),
            widget.getRelativeY() == widget.getOriginalY() ? -1 : widget.getRelativeY());
        // A negative non-native offset does not survive native revalidation, so it cannot
        // be captured as a persistent override through this public API.
        restorableBaseline = (widget.getRelativeX() >= 0 || widget.getRelativeX() == widget.getOriginalX())
            && (widget.getRelativeY() >= 0 || widget.getRelativeY() == widget.getOriginalY());
    }

    boolean nativePosition(Client client)
    {
        if (!restorableBaseline || client.getWidget(widget.getId()) != widget)
        {
            applied = null;
            return false;
        }
        if (applied != null)
        {
            // There is no public forced-position getter. Do not clear a later owner's position.
            if (!atAppliedOrNativeReset() && !atBaseline())
            {
                applied = null;
                return false;
            }
            // Reapply our captured baseline even after a partial native reset: the other
            // axis can still contain our previous translation. Never accumulate that offset.
            widget.setForcedPosition(baseline.x, baseline.y);
            applied = null;
            widget.revalidate();
        }
        return true;
    }

    void apply(Point position)
    {
        widget.setForcedPosition(position.x, position.y);
        applied = new Point(position);
    }

    boolean stillOwned(Client client)
    {
        return applied != null && client.getWidget(widget.getId()) == widget
            && (atAppliedOrNativeReset() || atBaseline());
    }

    private boolean atAppliedOrNativeReset()
    {
        // setForcedPosition accepts signed coordinates immediately, but native revalidation
        // retains only non-negative axes. Recognize that reset without surrendering ownership.
        return (widget.getRelativeX() == applied.x
                || (applied.x < 0 && widget.getRelativeX() == widget.getOriginalX()))
            && (widget.getRelativeY() == applied.y
                || (applied.y < 0 && widget.getRelativeY() == widget.getOriginalY()));
    }

    private boolean atBaseline()
    {
        return at(baseline.x == -1 ? widget.getOriginalX() : baseline.x,
            baseline.y == -1 ? widget.getOriginalY() : baseline.y);
    }

    private boolean at(int x, int y)
    {
        return widget.getRelativeX() == x && widget.getRelativeY() == y;
    }
}
