package com.centeredinterfaces;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(InterfacePositionConfig.GROUP)
public interface InterfacePositionConfig extends Config
{
    // Retain the original group and bank keys so existing profiles survive the rename.
    String GROUP = "rsabBankPosition";

    @ConfigSection(name = "Bank", description = "Bank window positioning", position = 0, closedByDefault = true)
    String BANK_SECTION = "bank";

    @ConfigSection(name = "Bank PIN", description = "Bank PIN entry window positioning", position = 1, closedByDefault = true)
    String BANK_PIN_SECTION = "bankPin";

    @ConfigSection(name = "Slayer Rewards", description = "Slayer Rewards window positioning", position = 9, closedByDefault = true)
    String SLAYER_SECTION = "slayerRewards";

    @ConfigSection(name = "Settings", description = "All Settings window positioning", position = 6, closedByDefault = true)
    String SETTINGS_SECTION = "settings";

    @ConfigSection(name = "Skill guides", description = "Skill guides window positioning", position = 8, closedByDefault = true)
    String SKILL_GUIDE_SECTION = "skillGuide";

    @ConfigSection(name = "Shops", description = "Shops window positioning", position = 7, closedByDefault = true)
    String SHOP_SECTION = "shop";

    @ConfigSection(name = "Deposit boxes", description = "Deposit boxes window positioning", position = 4, closedByDefault = true)
    String DEPOSIT_BOX_SECTION = "depositBox";

    @ConfigSection(name = "Grand Exchange", description = "Grand Exchange window positioning", position = 5, closedByDefault = true)
    String GRAND_EXCHANGE_SECTION = "grandExchange";

    @ConfigSection(name = "Collection Log", description = "Collection Log window positioning", position = 2, closedByDefault = true)
    String COLLECTION_LOG_SECTION = "collectionLog";

    @ConfigSection(name = "Combat Tasks", description = "Combat Tasks window positioning", position = 3, closedByDefault = true)
    String COMBAT_TASKS_SECTION = "combatTasks";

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

    @ConfigItem(keyName = "bankPinEnabled", name = "Reposition Bank PIN", section = BANK_PIN_SECTION, position = 0,
        description = "Enable centering and Alt-drag for the Bank PIN entry window.")
    default boolean bankPinEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "bankPinMode", name = "Position mode", section = BANK_PIN_SECTION, position = 1,
        description = "Center the Bank PIN entry window or use its saved position. Alt-drag the title in either mode to save a position.")
    default InterfacePositionMode bankPinMode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "bankPinSavedPosition", name = "Saved Bank PIN position", hidden = true,
        description = "Bank PIN window position in logical canvas pixels, saved in the current RuneLite profile.")
    default String bankPinSavedPosition()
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

    @ConfigItem(keyName = "skillGuideEnabled", name = "Reposition skill guides", section = SKILL_GUIDE_SECTION, position = 0,
        description = "Enable centering and Alt-drag for skill guides.")
    default boolean skillGuideEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "skillGuideMode", name = "Position mode", section = SKILL_GUIDE_SECTION, position = 1,
        description = "Center the skill guide window or use its saved position. Alt-drag the title in either mode to save a position.")
    default InterfacePositionMode skillGuideMode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "skillGuideSavedPosition", name = "Saved skill guide position", hidden = true,
        description = "Skill guides position in logical canvas pixels, saved in the current RuneLite profile.")
    default String skillGuideSavedPosition()
    {
        return "";
    }

    @ConfigItem(keyName = "shopEnabled", name = "Reposition shops", section = SHOP_SECTION, position = 0,
        description = "Enable centering and Alt-drag for shops.")
    default boolean shopEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "shopMode", name = "Position mode", section = SHOP_SECTION, position = 1,
        description = "Center the shop window or use its saved position. Alt-drag the title in either mode to save a position.")
    default InterfacePositionMode shopMode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "shopSavedPosition", name = "Saved shop position", hidden = true,
        description = "Shops position in logical canvas pixels, saved in the current RuneLite profile.")
    default String shopSavedPosition()
    {
        return "";
    }

    @ConfigItem(keyName = "depositBoxEnabled", name = "Reposition deposit boxes", section = DEPOSIT_BOX_SECTION, position = 0,
        description = "Enable centering and Alt-drag for deposit boxes.")
    default boolean depositBoxEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "depositBoxMode", name = "Position mode", section = DEPOSIT_BOX_SECTION, position = 1,
        description = "Center the deposit box window or use its saved position. Alt-drag the title in either mode to save a position.")
    default InterfacePositionMode depositBoxMode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "depositBoxSavedPosition", name = "Saved deposit box position", hidden = true,
        description = "Deposit boxes position in logical canvas pixels, saved in the current RuneLite profile.")
    default String depositBoxSavedPosition()
    {
        return "";
    }

    @ConfigItem(keyName = "grandExchangeEnabled", name = "Reposition Grand Exchange", section = GRAND_EXCHANGE_SECTION, position = 0,
        description = "Enable centering and Alt-drag for Grand Exchange.")
    default boolean grandExchangeEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "grandExchangeMode", name = "Position mode", section = GRAND_EXCHANGE_SECTION, position = 1,
        description = "Center the Grand Exchange window or use its saved position. Alt-drag the title in either mode to save a position.")
    default InterfacePositionMode grandExchangeMode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "grandExchangeSavedPosition", name = "Saved Grand Exchange position", hidden = true,
        description = "Grand Exchange position in logical canvas pixels, saved in the current RuneLite profile.")
    default String grandExchangeSavedPosition()
    {
        return "";
    }

    @ConfigItem(keyName = "collectionLogEnabled", name = "Reposition Collection Log", section = COLLECTION_LOG_SECTION, position = 0,
        description = "Enable centering and Alt-drag for Collection Log.")
    default boolean collectionLogEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "collectionLogMode", name = "Position mode", section = COLLECTION_LOG_SECTION, position = 1,
        description = "Center the Collection Log window or use its saved position. Alt-drag the title in either mode to save a position.")
    default InterfacePositionMode collectionLogMode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "collectionLogSavedPosition", name = "Saved Collection Log position", hidden = true,
        description = "Collection Log position in logical canvas pixels, saved in the current RuneLite profile.")
    default String collectionLogSavedPosition()
    {
        return "";
    }

    @ConfigItem(keyName = "combatTasksEnabled", name = "Reposition Combat Tasks", section = COMBAT_TASKS_SECTION, position = 0,
        description = "Enable centering and Alt-drag for Combat Tasks.")
    default boolean combatTasksEnabled()
    {
        return true;
    }

    @ConfigItem(keyName = "combatTasksMode", name = "Position mode", section = COMBAT_TASKS_SECTION, position = 1,
        description = "Center Combat Tasks or use its saved position. Alt-drag the title in either mode to save a position.")
    default InterfacePositionMode combatTasksMode()
    {
        return InterfacePositionMode.ALWAYS_CENTERED;
    }

    @ConfigItem(keyName = "combatTasksSavedPosition", name = "Saved Combat Tasks position", hidden = true,
        description = "Combat Tasks position in logical canvas pixels, saved in the current RuneLite profile.")
    default String combatTasksSavedPosition()
    {
        return "";
    }
}
