package snaypertihcreator.mineralslimes.common.vakpak.upgrade;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

public class VakPakUpgrade {

    public static final Codec<VakPakUpgrade> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            VakPakUpgradeType.CODEC.fieldOf("type").forGetter(VakPakUpgrade::getType),
            Codec.intRange(0, 255).fieldOf("level").forGetter(VakPakUpgrade::getLevel)
    ).apply(inst, VakPakUpgrade::new));

    public static final StreamCodec<ByteBuf, VakPakUpgrade> STREAM_CODEC = StreamCodec.composite(
            VakPakUpgradeType.STREAM_CODEC, VakPakUpgrade::getType,
            ByteBufCodecs.VAR_INT, VakPakUpgrade::getLevel,
            VakPakUpgrade::new
    );

    private final VakPakUpgradeType type;
    private int level;

    public VakPakUpgrade(@NotNull VakPakUpgradeType type, int level) {
        this.type = type;
        this.level = Math.max(0, Math.min(level, type.maxLevel()));
    }

    public void setLevel(int level) {
        this.level = Math.max(0, Math.min(level, type.maxLevel()));
    }

    public void addLevel() {
        setLevel(level + 1);
    }

    public void reset() {
        level = 0;
    }

    public boolean isMaxed() { return level >= type.maxLevel(); }
    public Component display() { return type.levelName(level); }

    public VakPakUpgradeType getType() { return type; }
    public int getLevel() { return level; }


    @Contract("_ -> new")
    public @NotNull VakPakUpgrade withLevel(int newLevel) { return new VakPakUpgrade(type, newLevel); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VakPakUpgrade other)) return false;
        return type.equals(other.type) && level == other.level;
    }

    @Override
    public int hashCode() { return 31 * type.hashCode() + level; }

    @Override
    public String toString() { return type.id() + "@" + level; }

}