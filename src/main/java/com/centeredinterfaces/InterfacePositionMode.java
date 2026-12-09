package com.centeredinterfaces;

public enum InterfacePositionMode
{
    ALWAYS_CENTERED("Always centered"),
    ALT_DRAG("Alt-drag (saved)");

    private final String label;

    InterfacePositionMode(String label)
    {
        this.label = label;
    }

    @Override
    public String toString()
    {
        return label;
    }
}
