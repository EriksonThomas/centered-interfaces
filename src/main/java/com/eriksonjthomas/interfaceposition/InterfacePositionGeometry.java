/*
 * Copyright (c) 2026, wukuna
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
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
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.runelite.api.widgets.Widget;

final class InterfacePositionGeometry
{
    private InterfacePositionGeometry()
    {
    }

    // Native cached canvas locations may still describe the previous frame after revalidation.
    static Rectangle bounds(Widget widget)
    {
        if (widget == null)
        {
            return new Rectangle();
        }
        Point location = new Point();
        Set<Widget> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Widget current = widget; current != null && visited.add(current); current = current.getParent())
        {
            location.translate(current.getRelativeX(), current.getRelativeY());
            Widget parent = current.getParent();
            if (parent != null)
            {
                location.translate(-parent.getScrollX(), -parent.getScrollY());
            }
        }
        return new Rectangle(location.x, location.y, widget.getWidth(), widget.getHeight());
    }

    static Point centered(Rectangle limits, Dimension window, Dimension canvas)
    {
        return clamp(new Point((canvas.width - window.width) / 2, (canvas.height - window.height) / 2), limits, window);
    }

    static Point clamp(Point desired, Rectangle limits, Dimension window)
    {
        int maxX = limits.x + Math.max(0, limits.width - window.width);
        int maxY = limits.y + Math.max(0, limits.height - window.height);
        return new Point(Math.max(limits.x, Math.min(maxX, desired.x)),
            Math.max(limits.y, Math.min(maxY, desired.y)));
    }

    /** -1 clears a forced axis; choose an adjacent on-canvas pixel instead of losing the override. */
    static Point safeForcedPosition(Point force, Point target, Dimension canvas, Dimension window)
    {
        Integer x = safeForcedAxis(force.x, target.x, canvas.width - window.width);
        Integer y = safeForcedAxis(force.y, target.y, canvas.height - window.height);
        return x == null || y == null ? null : new Point(x, y);
    }

    private static Integer safeForcedAxis(int force, int target, int maxTarget)
    {
        if (force < Short.MIN_VALUE || force > Short.MAX_VALUE)
        {
            return null;
        }
        if (force != -1)
        {
            return force;
        }
        if (target > 0)
        {
            return -2;
        }
        return target < maxTarget ? 0 : null;
    }

    static String encode(Point point)
    {
        return point.x + "," + point.y;
    }

    static Point decode(String value)
    {
        if (value == null || value.length() > 32)
        {
            return null;
        }
        String[] parts = value.split(",", -1);
        if (parts.length != 2)
        {
            return null;
        }
        try
        {
            return new Point(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
        }
        catch (NumberFormatException ignored)
        {
            return null;
        }
    }
}
