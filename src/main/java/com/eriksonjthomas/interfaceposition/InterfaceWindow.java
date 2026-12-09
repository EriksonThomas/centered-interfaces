package com.eriksonjthomas.interfaceposition;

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
            InterfaceID.Settings.DECLUTTER_BUTTON_CLICKZONE});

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
