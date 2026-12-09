package com.eriksonjthomas.interfaceposition;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Manual developer entry point for the owner; never invoked by tests. */
public final class InterfacePositionLauncher
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(InterfacePositionPlugin.class);
        RuneLite.main(args);
    }
}
