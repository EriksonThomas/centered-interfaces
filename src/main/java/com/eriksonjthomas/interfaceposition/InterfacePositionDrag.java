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
package com.eriksonjthomas.interfaceposition;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.runelite.api.widgets.Widget;
import net.runelite.client.input.MouseAdapter;

/** Shares immutable client-thread geometry with the mouse thread; never accesses live widgets there. */
final class InterfacePositionDrag extends MouseAdapter
{
    static final class Snapshot
    {
        final Widget window;
        final Widget modal;
        final Rectangle limits;
        final Rectangle bounds;
        final Rectangle title;
        final List<Rectangle> excluded;
        final String profile;

        Snapshot(Widget window, Widget modal, Rectangle limits, Rectangle bounds, Rectangle title,
            List<Rectangle> excluded, String profile)
        {
            this.window = window;
            this.modal = modal;
            this.limits = new Rectangle(limits);
            this.bounds = new Rectangle(bounds);
            this.title = new Rectangle(title);
            this.excluded = new ArrayList<>();
            for (Rectangle button : excluded)
            {
                this.excluded.add(new Rectangle(button));
            }
            this.profile = profile;
        }

        boolean sameContext(Snapshot other)
        {
            return other != null && window == other.window && modal == other.modal
                && limits.equals(other.limits) && bounds.width == other.bounds.width
                && bounds.height == other.bounds.height && Objects.equals(profile, other.profile);
        }
    }

    static final class Update
    {
        final Point point;
        final boolean released;

        Update(Point point, boolean released)
        {
            this.point = point;
            this.released = released;
        }
    }

    private Snapshot snapshot;
    private Snapshot start;
    private Point pressed;
    private Point point;
    private boolean captured;
    private boolean released;
    private boolean suppressClick;
    private boolean moved;

    synchronized void publish(Snapshot next)
    {
        snapshot = next;
    }

    synchronized Update poll(Snapshot current)
    {
        if (start == null)
        {
            return null;
        }
        if (!start.sameContext(current))
        {
            cancel();
            return null;
        }
        int dx = point.x - pressed.x;
        int dy = point.y - pressed.y;
        if (!moved && (long) dx * dx + (long) dy * dy < 16)
        {
            if (released)
            {
                start = null;
            }
            return null;
        }
        moved = true;
        Point desired = new Point(start.bounds.x + dx, start.bounds.y + dy);
        Update update = new Update(InterfacePositionGeometry.clamp(desired, start.limits,
            new Dimension(start.bounds.width, start.bounds.height)), released);
        if (released)
        {
            start = null;
        }
        return update;
    }

    synchronized void cancel()
    {
        snapshot = null;
        start = null;
        pressed = null;
        point = null;
        released = false;
        moved = false;
        // Finish consuming a captured gesture even if the window closes before its release.
    }

    synchronized void reset()
    {
        cancel();
        captured = false;
        suppressClick = false;
    }

    @Override
    public synchronized MouseEvent mousePressed(MouseEvent event)
    {
        if (event.getButton() == MouseEvent.BUTTON1)
        {
            // A fresh press also recovers from a release lost while the window lacked focus.
            if (captured)
            {
                start = null;
                captured = false;
            }
            suppressClick = false;
        }
        if (event.isConsumed() || captured || event.getButton() != MouseEvent.BUTTON1 || !event.isAltDown()
            || event.isControlDown() || event.isMetaDown() || event.isShiftDown() || snapshot == null)
        {
            return event;
        }
        Point candidate = event.getPoint();
        if (!snapshot.title.contains(candidate))
        {
            return event;
        }
        for (Rectangle excluded : snapshot.excluded)
        {
            if (excluded.contains(candidate))
            {
                return event;
            }
        }
        start = snapshot;
        pressed = candidate;
        point = candidate;
        captured = true;
        released = false;
        moved = false;
        event.consume();
        return event;
    }

    @Override
    public synchronized MouseEvent mouseDragged(MouseEvent event)
    {
        if (captured)
        {
            event.consume();
            if (start != null)
            {
                moveTo(event.getPoint());
            }
        }
        return event;
    }

    @Override
    public synchronized MouseEvent mouseReleased(MouseEvent event)
    {
        if (captured && event.getButton() == MouseEvent.BUTTON1)
        {
            event.consume();
            captured = false;
            suppressClick = true;
            if (start != null)
            {
                moveTo(event.getPoint());
                released = true;
            }
        }
        return event;
    }

    private void moveTo(Point next)
    {
        point = next;
        long dx = (long) point.x - pressed.x;
        long dy = (long) point.y - pressed.y;
        moved |= dx * dx + dy * dy >= 16;
    }

    @Override
    public synchronized MouseEvent mouseClicked(MouseEvent event)
    {
        if (suppressClick && event.getButton() == MouseEvent.BUTTON1)
        {
            event.consume();
            suppressClick = false;
        }
        return event;
    }

    @Override
    public synchronized MouseEvent mouseExited(MouseEvent event)
    {
        if (captured)
        {
            cancel();
        }
        return event;
    }
}
