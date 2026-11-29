package snaypertihcreator.mineralslimes.common.vakpak.upgrade;

import java.util.Map;

public final class UpgradesLikes {
    private UpgradesLikes() {}

    public interface VakPakUpgradesView {
            Map<VakPakUpgradeType, VakPakUpgrade> entries();
            int level(VakPakUpgradeLike type);
            boolean has(VakPakUpgradeLike type);
            boolean isMaxed(VakPakUpgradeType type);
            boolean isEmpty();
    }

    public interface VakPakUpgradesMutable extends VakPakUpgradesView {
        VakPakUpgrades withLevel(VakPakUpgradeLike type, int newLevel);
        VakPakUpgrades addLevel(VakPakUpgradeLike type);
        VakPakUpgrades reset(VakPakUpgradeType type);
        VakPakUpgrades resetAll();
    }
}
