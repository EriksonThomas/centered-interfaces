package com.centeredinterfaces;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Manual development entry point; never invoked by tests. */
public final class InterfacePositionLauncher
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(InterfacePositionPlugin.class);
        RuneLite.main(args);
    }
}
