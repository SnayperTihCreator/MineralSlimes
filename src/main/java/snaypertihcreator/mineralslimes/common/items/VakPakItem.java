package snaypertihcreator.mineralslimes.common.items;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.LangKeys;
import snaypertihcreator.mineralslimes.common.ModDataComponents;
import snaypertihcreator.mineralslimes.common.advancement.ModAdvancement;
import snaypertihcreator.mineralslimes.common.effect.ModEffects;
import snaypertihcreator.mineralslimes.common.mutabledata.MutableStackData;
import snaypertihcreator.mineralslimes.common.mutabledata.StackData;
import snaypertihcreator.mineralslimes.common.vakpak.inventory.InventoryLikes;
import snaypertihcreator.mineralslimes.common.vakpak.inventory.VakPakInventory;
import snaypertihcreator.mineralslimes.common.vakpak.inventory.VakPakSlot;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.VakPakUpgrades;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.IVakPakVacuumReactableBE;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.IVakPakVacuumReactableBlock;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.VakPakBlockVacuumRegistry;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.VakPakVacuumContext;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.GeckoLibUtil;

import snaypertihcreator.mineralslimes.MineralSlimes;

import java.util.List;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

public final class VakPakItem extends Item implements GeoItem {

    public enum VakPakState {
        NORMAL, SHOT, USED, SLOT_CHANGE;

        public static final Codec<VakPakState> VAKPAK_STATE_CODEC = Codec.STRING.xmap(VakPakState::valueOf, Enum::name);
        public static final StreamCodec<ByteBuf, VakPakState> VAKPAK_STATE_STREAM_CODEC =
                ByteBufCodecs.idMapper(ByIdMap.continuous(VakPakState::ordinal, VakPakState.values(), ByIdMap.OutOfBoundsStrategy.ZERO), VakPakState::ordinal);

        public int durationTicks() {
            return switch (this) {
                case SHOT, SLOT_CHANGE -> 8;
                case USED -> 5;
                default -> 0;
            };
        }
    }

    public static final String TAG_SHOT_PROJECTILE = "vakpak_shot_projectile";
    public static final String NBT_PASS_BARRIER_UNTIL = "vakpak_pass_barrier_until";
    public static final String NBT_PASSED_WALL_ID = "vakpak_passed_wall_id";
    public static final String NBT_LAST_WALL_TICK = "vakpak_last_wall_tick";
    public static final int SHOT_PASSTHROUGH_TICKS = 50;

    private static final double MAX_DISTANCE = 12.0;
    private static final double CONE_ANGLE_DEGREES = 60.0;
    private static final String LAST_SHOT_KEY = modLoc("vakpak_last_shot").toString();
    private static final int SHOT_COOLDOWN_TICKS = 5;
    private static final double MAX_PULL_SPEED  = 0.6;
    private static final double SPEED_PER_BLOCK = 0.12;
    private static final double ITEM_BLEND = 0.5;
    private static final double MOB_BLEND  = 0.4;
    private static final double ABSORB_DISTANCE = 0.75;

    public static final StackData<VakPakState> STATE =
            new StackData<>(ModDataComponents.VAKPAK_STATE, () -> VakPakState.NORMAL);
    public static final StackData<Long> STATE_TICK =
            new StackData<>(ModDataComponents.VAKPAK_STATE_TICK, () -> -1L);
    public static final MutableStackData<VakPakUpgrades> UPGRADES =
            new MutableStackData<>(ModDataComponents.VAKPAK_UPGRADES, VakPakUpgrades::new, VakPakUpgrades::empty);
    public static final MutableStackData<VakPakInventory> INVENTORY =
            new MutableStackData<>(ModDataComponents.VAKPAK_INVENTORY, VakPakInventory::new, VakPakInventory::new);

    public static final RawAnimation ANIM_SHOT = RawAnimation.begin().thenPlay("shot");
    public static final RawAnimation ANIM_USED = RawAnimation.begin().thenLoop("used");
    public static final RawAnimation ANIM_SLOT_CHANGE = RawAnimation.begin().thenPlay("slotchange");
    public static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public VakPakItem() {
        super(new Properties().stacksTo(1));
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    public static void markShotProjectile(@NotNull Entity entity, long currentTick) {
        entity.addTag(TAG_SHOT_PROJECTILE);
        CompoundTag data = entity.getPersistentData();
        data.putLong(NBT_PASS_BARRIER_UNTIL, currentTick + SHOT_PASSTHROUGH_TICKS);
        data.remove(NBT_PASSED_WALL_ID);
        data.remove(NBT_LAST_WALL_TICK);
    }

    public static void removeBypassTag(@NotNull Entity entity) {
        entity.removeTag(TAG_SHOT_PROJECTILE);
        CompoundTag data = entity.getPersistentData();
        data.remove(NBT_PASS_BARRIER_UNTIL);
        data.remove(NBT_PASSED_WALL_ID);
        data.remove(NBT_LAST_WALL_TICK);
    }

    public static boolean canPassWall(@NotNull Entity entity, long wallId, long currentTick) {
        if (!entity.getTags().contains(TAG_SHOT_PROJECTILE)) return false;

        CompoundTag data = entity.getPersistentData();
        long expiryTick = data.getLong(NBT_PASS_BARRIER_UNTIL);
        if (currentTick > expiryTick) {
            removeBypassTag(entity);
            return false;
        }

        if (entity.tickCount > 3 && (entity.onGround() || entity.getDeltaMovement().horizontalDistanceSqr() < 0.005)) {
            removeBypassTag(entity);
            return false;
        }

        if (data.contains(NBT_PASSED_WALL_ID)) {
            long passedWall = data.getLong(NBT_PASSED_WALL_ID);
            long lastTick = data.getLong(NBT_LAST_WALL_TICK);

            if (passedWall != wallId) {
                removeBypassTag(entity);
                return false;
            }

            if (currentTick - lastTick > 1) {
                removeBypassTag(entity);
                return false;
            }

            data.putLong(NBT_LAST_WALL_TICK, currentTick);
            return true;
        } else {
            data.putLong(NBT_PASSED_WALL_ID, wallId);
            data.putLong(NBT_LAST_WALL_TICK, currentTick);
            return true;
        }
    }

    public static VakPakInventory refreshInventory(ItemStack stack) {
        VakPakUpgrades upgrades = UPGRADES.getOrDefault(stack);
        INVENTORY.edit(stack, inventory -> inventory.updateForUpgrades(upgrades));
        return INVENTORY.getOrDefault(stack);
    }

    public static @NotNull InventoryLikes.VakPakInventoryView getInventory(@NotNull ItemStack stack) {
        return INVENTORY.getOrDefault(stack);
    }

    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean isSelected) {

				if (!level.isClientSide() && level.getGameTime() % 20 == 0 && entity instanceof ServerPlayer serverPlayer && UPGRADES.getOrDefault(stack).has(ModUpgradeTypes.SAFE_VACUUMING)) ModAdvancement.awardAdvancement(serverPlayer, modLoc("safe_spider"));


        VakPakState vps = STATE.getOrDefault(stack);
        if (vps != VakPakState.NORMAL && vps != VakPakState.USED) {
            long tick = STATE_TICK.getOrDefault(stack);
            if (tick >= 0 && level.getGameTime() - tick >= vps.durationTicks()) {
                STATE.set(stack, VakPakState.NORMAL);
            }
        }
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }

    public static void vacuumTick(@NotNull ServerPlayer player, @NotNull ItemStack stack) {
        Level level = player.level();
        if (level.isClientSide()) return;

        if (STATE.getOrDefault(stack) != VakPakState.USED) {
            STATE.set(stack, VakPakState.USED);
            STATE_TICK.set(stack, level.getGameTime());
        }

        VakPakUpgrades upgrades = UPGRADES.getOrDefault(stack);
        VakPakInventory inventory = new VakPakInventory(refreshInventory(stack));
        boolean changed = vacuumTargetedBlock(level, player, inventory, upgrades);

        Vec3 eyePos = player.getEyePosition();
        for (Entity entity : findTargetsInCone(level, player)) {
            if (!inventory.canVacuumEntity(entity, upgrades)) continue;
            pullEntityTowardsPlayer(entity, eyePos);
            if (entity instanceof ItemEntity ie) ie.setPickUpDelay(10);

            double absorbRadiusSqr = Mth.square(ABSORB_DISTANCE + entity.getBbWidth() * 0.5);
				    if (entity.getBoundingBox().distanceToSqr(eyePos) < absorbRadiusSqr - 1 && entity instanceof LivingEntity lEntity) lEntity.addEffect(new MobEffectInstance(ModEffects.DIZZY, 5, 0, false, false, false));;
            if (entity.getBoundingBox().distanceToSqr(eyePos) > absorbRadiusSqr) continue;
				    if (entity instanceof Spider && upgrades.has(ModUpgradeTypes.STRONG_VACUUMING) && !upgrades.has(ModUpgradeTypes.SAFE_VACUUMING)) {entity.discard(); ModAdvancement.awardAdvancement(player, MineralSlimes.modLoc("unsafe_spider")); continue;}
            if (inventory.canVacuumEntity(entity, upgrades)) {
                if (inventory.tryVacuumEntity(entity, upgrades)) changed = true;
            }
        }

        if (changed) INVENTORY.set(stack, inventory);
    }
    

    private static boolean vacuumTargetedBlock(Level level, @NotNull Player player, VakPakInventory inventory, VakPakUpgrades upgrades) {
        BlockHitResult hit = (BlockHitResult) player.pick(MAX_DISTANCE, 0.0F, true);
        if (hit.getType() != HitResult.Type.BLOCK) return false;

        BlockPos pos = hit.getBlockPos().immutable();
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return false;

        VakPakVacuumContext ctx = new VakPakVacuumContext(player, level, pos, state, upgrades, hit.getLocation());

        if (state.getBlock() instanceof IVakPakVacuumReactableBlock rb) {
            rb.onVakPakVacuum(ctx);
            if (ctx.isConsumed()) return true;
        }
        if (level.getBlockEntity(pos) instanceof IVakPakVacuumReactableBE rbe) {
            rbe.onVakPakVacuum(ctx);
            if (ctx.isConsumed()) return true;
        }
        var h = VakPakBlockVacuumRegistry.get(state.getBlock());
        if (h != null) {
            h.onVacuum(ctx);
            if (ctx.isConsumed()) return true;
        }

        return inventory.tryVacuumBlock(ctx, upgrades);
    }

    public static void shoot(@NotNull Player player, ItemStack stack) {
        Level level = player.level();
        if (level.isClientSide()) return;

        long now = level.getGameTime();
        long last = player.getPersistentData().getLong(LAST_SHOT_KEY);
        if (now - last < SHOT_COOLDOWN_TICKS) return;
        player.getPersistentData().putLong(LAST_SHOT_KEY, now);

        STATE.set(stack, VakPakState.SHOT);
        STATE_TICK.set(stack, now);

        refreshInventory(stack);
        VakPakInventory inventory = new VakPakInventory(INVENTORY.getOrDefault(stack));
        VakPakSlot slot = inventory.peekSelected();
        if (slot.isEmpty()) return;

        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = right.cross(look).normalize();

        Vec3 spawnPos = player.getEyePosition().add(look.scale(0.9)).add(right.scale(0.3)).add(up.scale(-0.25));
        Vec3 shootVec = look.scale(1.5);
        if (slot.shoot(level, player, spawnPos, shootVec)) {
            AABB spawnBox = new AABB(spawnPos.x - 1.2, spawnPos.y - 1.2, spawnPos.z - 1.2, spawnPos.x + 1.2, spawnPos.y + 1.2, spawnPos.z + 1.2);
            for (Entity e : level.getEntities((Entity) null, spawnBox, ent -> ent != player && ent.tickCount <= 1))
                markShotProjectile(e, now);

            if (slot.isEmpty()) inventory.clearSelected();
            INVENTORY.set(stack, inventory);
        }
    }

    private static @NotNull List<Entity> findTargetsInCone(@NotNull Level level, @NotNull Player player) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        double cosHalfAngle = Math.cos(Math.toRadians(CONE_ANGLE_DEGREES / 2.0));
        AABB searchBox = player.getBoundingBox().inflate(MAX_DISTANCE);

        return level.getEntities(player, searchBox, entity -> {
            if (entity instanceof Player) return false;
            if (!entity.isAlive()) return false;
            if (!(entity instanceof ItemEntity) && !(entity instanceof LivingEntity)) return false;

            Vec3 target = entity.getBoundingBox().getCenter();
            Vec3 toEntity = target.subtract(eyePos);
            double distance = toEntity.length();
            if (distance > MAX_DISTANCE || distance < 0.5) return false;
            if (lookVec.dot(toEntity.normalize()) <= cosHalfAngle) return false;

            BlockHitResult hit = level.clip(new ClipContext(eyePos, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            return hit.getType() == HitResult.Type.MISS;
        });
    }

    private static void pullEntityTowardsPlayer(@NotNull Entity entity, @NotNull Vec3 targetPos) {
        Vec3 toTarget = targetPos.subtract(entity.position());
        double dist = toTarget.length();
        if (dist < 1.0E-4) return;

        boolean isItem = entity instanceof ItemEntity;
        double weight = isItem ? 1.0 : 0.75;
        double speed = Math.min(MAX_PULL_SPEED, SPEED_PER_BLOCK * dist * weight);
        Vec3 desired = toTarget.scale(1.0 / dist).scale(speed);

        double blend = isItem ? ITEM_BLEND : MOB_BLEND;
        entity.setDeltaMovement(entity.getDeltaMovement().scale(1.0 - blend).add(desired.scale(blend)));
        entity.resetFallDistance();
        entity.hasImpulse = true;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (flag.hasShiftDown()) {
            VakPakUpgrades upgrades = UPGRADES.getOrDefault(stack);
            for (var upgrade: upgrades.entries().values()) tooltip.add(upgrade.display());
        }
        else tooltip.add(Component.translatable(LangKeys.ShiftInfo));
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public boolean shouldCauseReequipAnimation(@NotNull ItemStack oldStack, @NotNull ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 2, state -> {
            ItemStack stack = state.getData(DataTickets.ITEMSTACK);
            if (stack == null) return PlayState.STOP;

            VakPakState vps = STATE.getOrDefault(stack);
            return switch (vps) {
                case SHOT -> state.setAndContinue(ANIM_SHOT);
                case USED -> state.setAndContinue(ANIM_USED);
                case SLOT_CHANGE -> state.setAndContinue(ANIM_SLOT_CHANGE);
                default -> state.setAndContinue(ANIM_IDLE);
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
