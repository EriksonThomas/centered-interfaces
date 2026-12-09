package com.centeredinterfaces;

import java.util.function.Function;
import java.util.function.Predicate;
import net.runelite.api.gameval.InterfaceID;

/** Explicitly supported native windows; each has independent profile settings and input guards. */
enum InterfaceWindow
{
    BANK(InterfaceID.Bankmain.INFINITE, InterfaceID.Bankmain.UNIVERSE, InterfaceID.Bankmain.FRAME,
        InterfaceID.Bankmain.TITLE,
        "bankEnabled", "mode", "savedPosition",
        InterfacePositionConfig::bankEnabled, InterfacePositionConfig::mode, InterfacePositionConfig::savedPosition,
        new int[] {InterfaceID.Bankmain.INCINERATOR_CONFIRM, InterfaceID.Bankmain.BANKTAGS_POPUP_STRINGEXPORT_CONTAINER},
        new int[0],
        new int[] {InterfaceID.Bankmain.BANK_TUT, InterfaceID.Bankmain.CAPACITY_LAYER,
            InterfaceID.Bankmain.MENU_BUTTON, InterfaceID.Bankmain.WORNITEMS_BUTTON,
            InterfaceID.Bankmain.POPUP_BUTTON_IN, InterfaceID.Bankmain.POPUP_BUTTON_OUT,
            InterfaceID.Bankmain.POTIONSTORE_BUTTON, InterfaceID.Bankmain.BANKTUT_TOGGLE}),

    BANK_PIN(InterfaceID.BankpinKeypad.UNIVERSE, InterfaceID.BankpinKeypad.UNIVERSE, InterfaceID.BankpinKeypad.FRAME,
        InterfaceID.BankpinKeypad.TITLE,
        "bankPinEnabled", "bankPinMode", "bankPinSavedPosition",
        InterfacePositionConfig::bankPinEnabled, InterfacePositionConfig::bankPinMode,
        InterfacePositionConfig::bankPinSavedPosition,
        new int[0], new int[0],
        new int[] {InterfaceID.BankpinKeypad.A, InterfaceID.BankpinKeypad.B, InterfaceID.BankpinKeypad.C,
            InterfaceID.BankpinKeypad.D, InterfaceID.BankpinKeypad.E, InterfaceID.BankpinKeypad.F,
            InterfaceID.BankpinKeypad.G, InterfaceID.BankpinKeypad.H, InterfaceID.BankpinKeypad.I,
            InterfaceID.BankpinKeypad.J, InterfaceID.BankpinKeypad.CANCEL,
            InterfaceID.BankpinKeypad.FORGOTTEN_CONTAINER, InterfaceID.BankpinKeypad.FORGOTTEN}),

    SLAYER_REWARDS(InterfaceID.SlayerRewards.INFINITY, InterfaceID.SlayerRewards.UNIVERSE, InterfaceID.SlayerRewards.BORDER,
        -1,
        "slayerRewardsEnabled", "slayerRewardsMode", "slayerRewardsSavedPosition",
        InterfacePositionConfig::slayerRewardsEnabled, InterfacePositionConfig::slayerRewardsMode,
        InterfacePositionConfig::slayerRewardsSavedPosition,
        new int[] {InterfaceID.SlayerRewards.CONFIRM}, new int[] {InterfaceID.SlayerRewards.POPUP}, new int[0]),

    SETTINGS(InterfaceID.Settings.INFINITE, InterfaceID.Settings.UNIVERSE, InterfaceID.Settings.FRAME,
        -1,
        "settingsEnabled", "settingsMode", "settingsSavedPosition",
        InterfacePositionConfig::settingsEnabled, InterfacePositionConfig::settingsMode,
        InterfacePositionConfig::settingsSavedPosition,
        new int[] {InterfaceID.Settings.DROPDOWN_CONTAINER}, new int[] {InterfaceID.Settings.POPUP},
        new int[] {InterfaceID.Settings.CLOSE, InterfaceID.Settings.TOOLTIP_INSIDE_IF_CLICKZONE,
            InterfaceID.Settings.DECLUTTER_BUTTON_CLICKZONE}),

    SKILL_GUIDE(InterfaceID.SkillGuideV2.INFINITY, InterfaceID.SkillGuideV2.UNIVERSE, InterfaceID.SkillGuideV2.FRAME,
        -1, "skillGuideEnabled", "skillGuideMode", "skillGuideSavedPosition",
        InterfacePositionConfig::skillGuideEnabled, InterfacePositionConfig::skillGuideMode,
        InterfacePositionConfig::skillGuideSavedPosition,
        new int[0], new int[0], new int[] {InterfaceID.SkillGuideV2.CLOSE}, InterfaceID.SkillGuideV2.RESIZE_PREVIEW),

    SHOP(InterfaceID.Shopmain.UNIVERSE, InterfaceID.Shopmain.UNIVERSE, InterfaceID.Shopmain.FRAME,
        -1, "shopEnabled", "shopMode", "shopSavedPosition",
        InterfacePositionConfig::shopEnabled, InterfacePositionConfig::shopMode, InterfacePositionConfig::shopSavedPosition,
        new int[0], new int[0], new int[0]),

    DEPOSIT_BOX(InterfaceID.BankDepositbox.UNIVERSE, InterfaceID.BankDepositbox.UNIVERSE, InterfaceID.BankDepositbox.FRAME,
        -1, "depositBoxEnabled", "depositBoxMode", "depositBoxSavedPosition",
        InterfacePositionConfig::depositBoxEnabled, InterfacePositionConfig::depositBoxMode,
        InterfacePositionConfig::depositBoxSavedPosition,
        new int[] {InterfaceID.BankDepositbox.MENU_CONTAINER}, new int[] {InterfaceID.BankDepositbox.POPUP},
        new int[] {InterfaceID.BankDepositbox.MENU_BUTTON}),

    GRAND_EXCHANGE(InterfaceID.GeOffers.UNIVERSE, InterfaceID.GeOffers.CONTENTS, InterfaceID.GeOffers.FRAME,
        -1, "grandExchangeEnabled", "grandExchangeMode", "grandExchangeSavedPosition",
        InterfacePositionConfig::grandExchangeEnabled, InterfacePositionConfig::grandExchangeMode,
        InterfacePositionConfig::grandExchangeSavedPosition,
        new int[0], new int[] {InterfaceID.GeOffers.POPUP, InterfaceID.GeOffers.TOOLTIP},
        new int[] {InterfaceID.GeOffers.HISTORY}),

    GRAND_EXCHANGE_HISTORY(InterfaceID.GeHistory.UNIVERSE, InterfaceID.GeHistory.UNIVERSE, InterfaceID.GeHistory.FRAME,
        -1, "grandExchangeEnabled", "grandExchangeMode", "grandExchangeSavedPosition",
        InterfacePositionConfig::grandExchangeEnabled, InterfacePositionConfig::grandExchangeMode,
        InterfacePositionConfig::grandExchangeSavedPosition,
        new int[0], new int[0], new int[] {InterfaceID.GeHistory.EXCHANGE}),

    COMBAT_TASKS(InterfaceID.CaTasks.INFINITY, InterfaceID.CaTasks.UNIVERSE, InterfaceID.CaTasks.FRAME,
        -1, "combatTasksEnabled", "combatTasksMode", "combatTasksSavedPosition",
        InterfacePositionConfig::combatTasksEnabled, InterfacePositionConfig::combatTasksMode,
        InterfacePositionConfig::combatTasksSavedPosition,
        new int[] {InterfaceID.CaTasks.BURGER_MENU_OVERLAY, InterfaceID.CaTasks.BURGER_MENU_FRAME,
            InterfaceID.CaTasks.TUTORIAL_HIGHLIGHT, InterfaceID.CaTasks.DROPDOWN_CONTAINER},
        new int[] {InterfaceID.CaTasks.TOOLTIP}, new int[] {InterfaceID.CaTasks.BURGER_BTN_MENU}),

    COLLECTION_LOG(InterfaceID.Collection.INFINITY, InterfaceID.Collection.UNIVERSE, InterfaceID.Collection.FRAME,
        -1, "collectionLogEnabled", "collectionLogMode", "collectionLogSavedPosition",
        InterfacePositionConfig::collectionLogEnabled, InterfacePositionConfig::collectionLogMode,
        InterfacePositionConfig::collectionLogSavedPosition,
        new int[] {InterfaceID.Collection.BURGER_MENU_OVERLAY, InterfaceID.Collection.BURGER_MENU_FRAME}, new int[0],
        new int[] {InterfaceID.Collection.CLOSE, InterfaceID.Collection.BURGER_BTN_MENU,
            InterfaceID.Collection.SEARCH_TOGGLE_CLICKZONE, InterfaceID.Collection.SEARCH_BUTTON,
            InterfaceID.Collection.SEARCH_TOGGLE}, InterfaceID.Collection.RESIZE_PREVIEW);

    final int rootId;
    final int windowId;
    final int frameId;
    final int titleId;
    final String enabledKey;
    final String modeKey;
    final String savedKey;
    final int[] modalIds;
    final int[] popupHolderIds;
    final int[] controlIds;
    final int resizePreviewId;
    private final Predicate<InterfacePositionConfig> enabled;
    private final Function<InterfacePositionConfig, InterfacePositionMode> mode;
    private final Function<InterfacePositionConfig, String> saved;

    InterfaceWindow(int rootId, int windowId, int frameId, int titleId,
        String enabledKey, String modeKey, String savedKey,
        Predicate<InterfacePositionConfig> enabled,
        Function<InterfacePositionConfig, InterfacePositionMode> mode,
        Function<InterfacePositionConfig, String> saved,
        int[] modalIds, int[] popupHolderIds, int[] controlIds)
    {
        this(rootId, windowId, frameId, titleId, enabledKey, modeKey, savedKey,
            enabled, mode, saved, modalIds, popupHolderIds, controlIds, -1);
    }

    InterfaceWindow(int rootId, int windowId, int frameId, int titleId,
        String enabledKey, String modeKey, String savedKey,
        Predicate<InterfacePositionConfig> enabled,
        Function<InterfacePositionConfig, InterfacePositionMode> mode,
        Function<InterfacePositionConfig, String> saved,
        int[] modalIds, int[] popupHolderIds, int[] controlIds, int resizePreviewId)
    {
        this.rootId = rootId;
        this.windowId = windowId;
        this.frameId = frameId;
        this.titleId = titleId;
        this.enabledKey = enabledKey;
        this.modeKey = modeKey;
        this.savedKey = savedKey;
        this.enabled = enabled;
        this.mode = mode;
        this.saved = saved;
        this.modalIds = modalIds;
        this.popupHolderIds = popupHolderIds;
        this.controlIds = controlIds;
        this.resizePreviewId = resizePreviewId;
    }

    boolean enabled(InterfacePositionConfig config)
    {
        return enabled.test(config);
    }

    InterfacePositionMode mode(InterfacePositionConfig config)
    {
        return mode.apply(config);
    }

    String savedPosition(InterfacePositionConfig config)
    {
        return saved.apply(config);
    }

    int groupId()
    {
        return rootId >>> 16;
    }

    boolean resetsPosition(String key)
    {
        return modeKey.equals(key) || enabledKey.equals(key);
    }
}
