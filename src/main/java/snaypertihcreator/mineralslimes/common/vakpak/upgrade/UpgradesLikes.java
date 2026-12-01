package snaypertihcreator.mineralslimes.common.vakpak.upgrade;

import net.minecraft.network.chat.Component;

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
        void withLevel(VakPakUpgradeLike type, int newLevel);
        void addLevel(VakPakUpgradeLike type);
        VakPakUpgrades reset(VakPakUpgradeType type);
        VakPakUpgrades resetAll();
    }

    public interface VakPakUpgradeLike {
        VakPakUpgradeType getType();
        Component displayName();
        Component levelName(int level);
    }
}
