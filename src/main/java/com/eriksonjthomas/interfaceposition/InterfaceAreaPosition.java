package com.eriksonjthomas.interfaceposition;

import java.awt.Point;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;

/** Owns only one temporary foreground-container translation, never native size or position inputs. */
final class InterfaceAreaPosition
{
    final Widget widget;
    private Point applied;

    InterfaceAreaPosition(Widget widget)
    {
        this.widget = widget;
    }

    boolean nativePosition(Client client)
    {
        if (client.getWidget(widget.getId()) != widget)
        {
            applied = null;
            return false;
        }
        if (applied != null)
        {
            // There is no public forced-position getter. Do not clear a later owner's position.
            if (widget.getRelativeX() != applied.x || widget.getRelativeY() != applied.y)
            {
                applied = null;
                return false;
            }
            widget.setForcedPosition(-1, -1);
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
            && widget.getRelativeX() == applied.x && widget.getRelativeY() == applied.y;
    }
}
