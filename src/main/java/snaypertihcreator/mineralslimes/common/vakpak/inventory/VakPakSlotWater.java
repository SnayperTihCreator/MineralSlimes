package snaypertihcreator.mineralslimes.common.vakpak.inventory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.entity.ModEntities;
import snaypertihcreator.mineralslimes.common.entity.WaterBullet;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.BlockVacuumContext;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.VPVacuumContext;

import java.util.Objects;
import java.util.Optional;

public final class VakPakSlotWater extends VakPakSlot {

    public static final int BUCKET_MB = 1000;
    public static final int SHOOT_COST_MB = 250;
    public static final float PROJECTILE_SPEED = 2.5F;
    public static final float PROJECTILE_INACCURACY = 1.0F;
    public static final String DISPLAY_NAME = "mineralslimes.vakpak.water_slot";

    public static final MapCodec<VakPakSlotWater> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.INT.optionalFieldOf("millibuckets").forGetter(VakPakSlotWater::savedMillibuckets)
    ).apply(inst, opt -> new VakPakSlotWater(opt.orElse(0))));

    public static final VakPakSlotType.BlockSlotFactory FACTORY = new VakPakSlotType.BlockSlotFactory() {
        @Override
        public boolean canCreate(@NotNull BlockState state, UpgradesLikes.VakPakUpgradesView upgrades) {
            return state.getBlock() == Blocks.WATER;
        }

        @Contract("_ -> new")
        @Override
        public @NotNull VakPakSlot create(@NotNull BlockVacuumContext ctx) {
            ctx.getLevel().setBlock(ctx.getPos(), Blocks.AIR.defaultBlockState(), 3);
            ctx.getLevel().playSound(null, ctx.getPos(), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            return new VakPakSlotWater(BUCKET_MB);
        }
    };

    private int millibuckets;

    public VakPakSlotWater(int millibuckets) {
        this.millibuckets = Math.max(0, millibuckets);
    }

    public VakPakSlotWater() {
        this(0);
    }

    private Optional<Integer> savedMillibuckets() {
        return millibuckets > 0 ? Optional.of(millibuckets) : Optional.empty();
    }

    public int millibuckets() {
        return millibuckets;
    }

    public static int capacity(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        return VakPakUtil.getCapacity(upgrades)/2*1000;
    }

    public boolean isFull(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        return millibuckets >= capacity(upgrades);
    }

    public boolean canShoot() {
        return millibuckets >= SHOOT_COST_MB;
    }

    public void addMillibuckets(int amount, @Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        int maxCap = capacity(upgrades);
        int added = Math.clamp(amount, 0, Math.max(0, maxCap - millibuckets));
        millibuckets += added;
    }

    @Override
    public VakPakSlotType getType() {
        return VakPakSlotType.WATER;
    }

    @Override
    public boolean isEmpty() {
        return millibuckets <= 0;
    }

    @Override
    public VakPakSlot copy() {
        return new VakPakSlotWater(millibuckets);
    }

    @Override
    public Component displayName() {
        return Component.translatable(DISPLAY_NAME, millibuckets, capacity(null));
    }

    @Override
    public boolean shoot(Level level, Player player, Vec3 spawnPos, Vec3 shootVec) {
        if (!canShoot()) return false;

        WaterBullet shot = new WaterBullet(ModEntities.WATER_BULLET.get(), level);
        shot.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), player.getXRot());
        shot.setOwner(player);
        shot.shoot(shootVec.x, shootVec.y, shootVec.z, PROJECTILE_SPEED, PROJECTILE_INACCURACY);
        if (!level.addFreshEntity(shot)) return false;
        millibuckets -= SHOOT_COST_MB;

        level.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z, SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.8F, 1.2F);
        return true;
    }

    @Override
    public boolean canStackBlock(BlockVacuumContext ctx) {
        return !isFull(ctx.upgrades()) && ctx.getState().getBlock() == Blocks.WATER;
    }

    @Override
    public boolean vacuumBlock(BlockVacuumContext ctx) {
        if (!canStackBlock(ctx)) return false;
        ctx.getLevel().setBlock(ctx.getPos(), Blocks.AIR.defaultBlockState(), 3);
        ctx.getLevel().playSound(null, ctx.getPos(), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        addMillibuckets(BUCKET_MB, ctx.upgrades());
        return true;
    }

    @Override
    public boolean canAcceptNewSlot(VakPakSlotType newType) {
        return isEmpty() && newType == getType();
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof VakPakSlotWater other && this.millibuckets == other.millibuckets;
    }

    @Override
    public int hashCode() {
        return Objects.hash(millibuckets);
    }
}