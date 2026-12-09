package com.eriksonjthomas.interfaceposition;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(InterfacePositionConfig.GROUP)
public interface InterfacePositionConfig extends Config
{
    // Retain the original group and bank keys so existing profiles survive the rename.
    String GROUP = "rsabBankPosition";

    @ConfigSection(name = "Bank", description = "Bank window positioning", position = 0)
    String BANK_SECTION = "bank";

    @ConfigSection(name = "Slayer Rewards", description = "Slayer Rewards window positioning", position = 1)
    String SLAYER_SECTION = "slayerRewards";

    @ConfigSection(name = "Settings", description = "All Settings window positioning", position = 2)
    String SETTINGS_SECTION = "settings";

    @ConfigItem(keyName = "bankEnabled", name = "Reposition bank", section = BANK_SECTION, position = 0,
        description = "Enable centering and Alt-drag for the bank.")
    default boolean bankEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "mode", name = "Position mode", section = BANK_SECTION, position = 1,
        description = "Center the bank in the game canvas, or use a saved position. Alt-drag the title in either mode to save and switch to Alt-drag. Resizable mode only.")
    default InterfacePositionMode mode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "savedPosition", name = "Saved position", hidden = true,
        description = "Bank position in logical canvas pixels, saved in the current RuneLite profile.")
    default String savedPosition()
    {
        return "";
    }

    @ConfigItem(keyName = "slayerRewardsEnabled", name = "Reposition Slayer Rewards", section = SLAYER_SECTION, position = 0,
        description = "Enable centering and Alt-drag for Slayer Rewards.")
    default boolean slayerRewardsEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "slayerRewardsMode", name = "Position mode", section = SLAYER_SECTION, position = 1,
        description = "Center Slayer Rewards or use its saved position. Alt-drag the title in either mode to save a position.")
    default InterfacePositionMode slayerRewardsMode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "slayerRewardsSavedPosition", name = "Saved Slayer Rewards position", hidden = true,
        description = "Slayer Rewards position in logical canvas pixels, saved in the current RuneLite profile.")
    default String slayerRewardsSavedPosition()
    {
        return "";
    }

    @ConfigItem(keyName = "settingsEnabled", name = "Reposition Settings", section = SETTINGS_SECTION, position = 0,
        description = "Enable centering and Alt-drag for All Settings.")
    default boolean settingsEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "settingsMode", name = "Position mode", section = SETTINGS_SECTION, position = 1,
        description = "Center All Settings or use its saved position. Alt-drag the title in either mode to save a position.")
    default InterfacePositionMode settingsMode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "settingsSavedPosition", name = "Saved Settings position", hidden = true,
        description = "All Settings position in logical canvas pixels, saved in the current RuneLite profile.")
    default String settingsSavedPosition()
    {
        return "";
    }
}
