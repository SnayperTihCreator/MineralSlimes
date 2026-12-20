package snaypertihcreator.mineralslimes.common.vakpak.upgrade;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public final class VakPakUpgrades implements UpgradesLikes.VakPakUpgradesMutable{

    public static final Codec<VakPakUpgrades> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.unboundedMap(VakPakUpgradeType.CODEC, VakPakUpgrade.CODEC)
                    .fieldOf("upgrades")
                    .forGetter(VakPakUpgrades::entries)
    ).apply(inst, VakPakUpgrades::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, VakPakUpgrades> STREAM_CODEC = new StreamCodec<>() {
        @Contract("_ -> new")
        @Override
        public @NotNull VakPakUpgrades decode(@NotNull RegistryFriendlyByteBuf buf) {
            int size = buf.readVarInt();
            Map<VakPakUpgradeType, VakPakUpgrade> map = new HashMap<>();
            for (int i = 0; i < size; i++) {
                VakPakUpgrade upgrade = VakPakUpgrade.STREAM_CODEC.decode(buf);
                map.put(upgrade.getType(), upgrade);
            }
            return new VakPakUpgrades(map);
        }

        @Override
        public void encode(@NotNull RegistryFriendlyByteBuf buf, @NotNull VakPakUpgrades upgrades) {
            Map<VakPakUpgradeType, VakPakUpgrade> map = upgrades.entries();
            buf.writeVarInt(map.size());
            for (VakPakUpgrade upgrade : map.values()) {
                VakPakUpgrade.STREAM_CODEC.encode(buf, upgrade);
            }
        }
    };

    private final Map<VakPakUpgradeType, VakPakUpgrade> upgrades;

    public VakPakUpgrades(Map<VakPakUpgradeType, VakPakUpgrade> upgrades) {
        this.upgrades = new HashMap<>(upgrades);
    }

    public VakPakUpgrades(@NotNull VakPakUpgrades other) {
        this.upgrades = new HashMap<>();
        other.upgrades.forEach((type, upgrade) ->
                this.upgrades.put(type, new VakPakUpgrade(type, upgrade.getLevel())));
    }

    @Contract(" -> new")
    public static @NotNull VakPakUpgrades empty(){
        return new VakPakUpgrades(new HashMap<>());
    }

    @Contract(pure = true)
    public @NotNull @UnmodifiableView Map<VakPakUpgradeType, VakPakUpgrade> entries() {
        return Collections.unmodifiableMap(upgrades);
    }

    @Override
    public boolean isEmpty() {
        return upgrades.isEmpty();
    }

    public int level(@NotNull UpgradesLikes.VakPakUpgradeLike type) {
        VakPakUpgrade upgrade = upgrades.get(type.getType());
        return upgrade == null ? 0 : upgrade.getLevel();
    }

    public boolean has(UpgradesLikes.VakPakUpgradeLike type) {
        return level(type) > 0;
    }

    public boolean isMaxed(VakPakUpgradeType type) {
        return level(type) >= type.maxLevel();
    }

    public void withLevel(UpgradesLikes.VakPakUpgradeLike type, int newLevel) {
        VakPakUpgradeType upgradeType = type.getType();

        if (newLevel <= 0) {
            upgrades.remove(upgradeType);
            return;
        }

        VakPakUpgrade upgrade = upgrades.get(upgradeType);

        if (upgrade == null) upgrades.put(upgradeType, new VakPakUpgrade(upgradeType, newLevel));
        else upgrade.setLevel(newLevel);

    }

    public void addLevel(UpgradesLikes.VakPakUpgradeLike type) {
        withLevel(type, level(type) + 1);
    }

    public VakPakUpgrades reset(VakPakUpgradeType type) {
        upgrades.remove(type);
        return this;
    }

    public VakPakUpgrades resetAll() {
        upgrades.clear();
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VakPakUpgrades other)) return false;
        return upgrades.equals(other.upgrades);
    }

    @Override
    public int hashCode() { return upgrades.hashCode(); }

    @Override
    public String toString() {
        return upgrades.values().stream().map(u -> u.getType() + "=" + u.getLevel()).collect(Collectors.joining(", ", "Upgrades[", "]"));
    }
}