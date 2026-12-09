package com.eriksonjthomas.bankposition;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Manual developer entry point for the owner; never invoked by tests. */
public final class BankPositionLauncher
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(BankPositionPlugin.class);
        RuneLite.main(args);
    }
}
