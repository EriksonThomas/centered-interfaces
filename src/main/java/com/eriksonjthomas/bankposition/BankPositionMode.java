package com.eriksonjthomas.bankposition;

public enum BankPositionMode
{
    ALWAYS_CENTERED("Always centered"),
    ALT_DRAG("Alt-drag (saved)");

    private final String label;

    BankPositionMode(String label)
    {
        this.label = label;
    }

    @Override
    public String toString()
    {
        return label;
    }
}
