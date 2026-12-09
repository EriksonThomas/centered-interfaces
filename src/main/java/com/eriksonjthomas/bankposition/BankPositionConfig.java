package com.eriksonjthomas.bankposition;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(BankPositionConfig.GROUP)
public interface BankPositionConfig extends Config
{
    String GROUP = "rsabBankPosition";

    @ConfigItem(keyName = "mode", name = "Position Mode", position = 0,
        description = "Center the bank in the game canvas, or use a saved position. Alt-drag the title in either mode to save and switch to Alt-drag. Resizable mode only.")
    default BankPositionMode mode()
    {
        return BankPositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "savedPosition", name = "Saved position", hidden = true,
        description = "Bank position in logical canvas pixels, saved in the current RuneLite profile.")
    default String savedPosition()
    {
        return "";
    }
}
