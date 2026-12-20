package snaypertihcreator.mineralslimes.common.entity.slimes;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.entity.goal.*;
import snaypertihcreator.mineralslimes.common.entity.slime.*;
import snaypertihcreator.mineralslimes.common.fence.helpers.CorralGeometry;
import snaypertihcreator.mineralslimes.common.slime.Diet;
import snaypertihcreator.mineralslimes.common.slime.LocomotionType;
import snaypertihcreator.mineralslimes.common.slime.SlimeGenetics;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class AbstractSlimeEntity extends PathfinderMob implements GeoEntity {
    public static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(AbstractSlimeEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> DATA_SATURATION =
            SynchedEntityData.defineId(AbstractSlimeEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> DATA_LOCOMOTION =
            SynchedEntityData.defineId(AbstractSlimeEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<String> DATA_PRIMARY =
            SynchedEntityData.defineId(AbstractSlimeEntity.class, EntityDataSerializers.STRING);
    public static final EntityDataAccessor<String> DATA_SECONDARY =
            SynchedEntityData.defineId(AbstractSlimeEntity.class, EntityDataSerializers.STRING);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final SlimeVitals vitals = new SlimeVitals(this);
    private final SlimeFeeding feeding = new SlimeFeeding(this);
    private final SlimeAnimations animations = new SlimeAnimations(this);

    private SlimeType primaryCache = null;
    private SlimeType secondaryCache = null;
    private boolean geneticsCached = false;

    private int wallBounceCooldown = 0;
    private boolean inCorral = false;
    private int corralCheckCooldown = 0;

    protected AbstractSlimeEntity(EntityType<? extends AbstractSlimeEntity> type, Level level) {
        super(type, level);
        this.moveControl = new SlimeMoveControl(this);
        this.vitals.setSaturationToMax();

        this.setPathfindingMalus(PathType.WATER, 0.0F);
        this.setPathfindingMalus(PathType.WATER_BORDER, 0.0F);

        if (this.slimeType().fireImmune()) {
            this.setPathfindingMalus(PathType.LAVA, 0.0F);
            this.setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
            this.setPathfindingMalus(PathType.DAMAGE_FIRE, 0.0F);
        }

        if (!level.isClientSide)
            this.setLocomotion(this.slimeType().baseLocomotion());
    }

    public SlimeVitals vitals() { return this.vitals; }
    public SlimeFeeding feeding() { return this.feeding; }
    public SlimeAnimations animations() { return this.animations; }

    private void invalidateGeneticsCache() {
        this.primaryCache = null;
        this.secondaryCache = null;
        this.geneticsCached = false;
    }

    private void ensureGeneticsCache() {
        if (this.geneticsCached) return;

        SlimeGenetics genetics = this.getGenetics();

        this.primaryCache = ModSlimes.find(genetics.primary())
                .map(ModSlimes.Entry::slimeType).orElseGet(ModSlimes.PINK::slimeType);

        if (genetics.secondary() != null) {
            this.secondaryCache = ModSlimes.find(genetics.secondary())
                    .map(ModSlimes.Entry::slimeType).orElse(null);
        } else this.secondaryCache = null;
        this.geneticsCached = true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        if (this.inCorral) return false;
        if (CorralGeometry.isInsideCorral(this.level(), this.position())) {
            this.inCorral = true;
            return false;
        }
        return super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return this.inCorral || super.requiresCustomPersistence();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, SlimeVitals.SlimeState.NORMAL.ordinal());
        builder.define(DATA_SATURATION, 100);
        builder.define(DATA_LOCOMOTION, LocomotionType.BOUNCE.ordinal());

        String initialPrimary = ModSlimes.find(this.getType())
                .map(e -> e.type().getId().toString()).orElse("mineralslimes:pink");
        builder.define(DATA_PRIMARY, initialPrimary);
        builder.define(DATA_SECONDARY, "");
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_LOCOMOTION.equals(key) || DATA_PRIMARY.equals(key) || DATA_SECONDARY.equals(key)) {
            this.invalidateGeneticsCache();
            this.refreshDimensions();
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, @NotNull DamageSource source) {
        if (fallDistance >= 1.5f) {
            this.resetFallDistance();
            this.animations().play("squash");
        }
        return false;
    }

    @Override
    protected @NotNull Vec3 getPassengerAttachmentPoint(@NotNull Entity passenger, @NotNull EntityDimensions dimensions, float partialTick) {
        if (passenger instanceof AbstractSlimeEntity)
            return new Vec3(0.0D, dimensions.height() * 0.78D, 0.0D);
        return super.getPassengerAttachmentPoint(passenger, dimensions, partialTick);
    }

    @Override
    public boolean fireImmune() {
        boolean primaryImmune = this.primaryType().fireImmune();
        boolean secondaryImmune = this.secondaryType().map(SlimeType::fireImmune).orElse(false);
        return primaryImmune || secondaryImmune;
    }

    @Override
    public void aiStep() {
        super.aiStep();

        boolean shouldFloat = this.isInFluidType((fluidType, height) -> {
            if (fluidType == NeoForgeMod.LAVA_TYPE.value())
                return this.fireImmune() && height > 0.15D;
            return height > 0.15D;
        });

        if (shouldFloat) {
            Vec3 vel = this.getDeltaMovement();
            this.setDeltaMovement(vel.x * 0.92D, Math.min(vel.y + 0.06D, 0.18D), vel.z * 0.92D);
            this.hasImpulse = true;
        }

        if (this.wallBounceCooldown > 0)
            this.wallBounceCooldown--;

        if (this.level().isClientSide) return;

        if (--this.corralCheckCooldown <= 0) {
            this.corralCheckCooldown = 40 + this.random.nextInt(20);
            this.inCorral = CorralGeometry.isInsideCorral(this.level(), this.position());
        }

        if (this.horizontalCollision && !this.feeding().isEating() &&
                this.getLocomotion() != LocomotionType.ROLL && this.wallBounceCooldown == 0) {
            Vec3 vel = this.getDeltaMovement();
            if (vel.horizontalDistanceSqr() > 0.01) {
                this.setDeltaMovement(-vel.x * 0.6, 0.25, -vel.z * 0.6);
                this.hasImpulse = true;
                this.wallBounceCooldown = 10;
                this.animations().play("squash");
            }
        }

        this.vitals.tick();
        this.feeding.tick();
    }

    @Override
    public boolean canDrownInFluidType(@NotNull FluidType type) {
        if (type == NeoForgeMod.LAVA_TYPE.value() && this.fireImmune())
            return false;
        if (type == NeoForgeMod.WATER_TYPE.value() && this.getLocomotion() == LocomotionType.SLIDE)
            return false;
        return super.canDrownInFluidType(type);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(0, new SlimeFloatGoal(this));
        if (!Diet.hasFlag(slimeType().dietFlags(), Diet.NONE))
            this.goalSelector.addGoal(1, new SlimeEatGoal(this));

        if (slimeType().canUse(LocomotionType.ROLL))
            this.goalSelector.addGoal(2, new SlimeRollGoal(this, 40));

        if (slimeType().canUse(LocomotionType.STALK))
            this.goalSelector.addGoal(3, new SlimeStalkGoal(this));

        this.goalSelector.addGoal(4, new SlimeStackGoal(this));
        this.goalSelector.addGoal(4, new SlimeTowerEscapeGoal(this));
        this.goalSelector.addGoal(5, new SlimeRandomJumpGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.feeding.isEating()) this.feeding.abort();
        this.vitals.save(tag);
        tag.putString("PrimarySlime", this.entityData.get(DATA_PRIMARY));
        tag.putString("SecondarySlime", this.entityData.get(DATA_SECONDARY));
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.vitals.load(tag);

        if (tag.contains("PrimarySlime")) {
            this.entityData.set(DATA_PRIMARY, tag.getString("PrimarySlime"));
            this.entityData.set(DATA_SECONDARY, tag.getString("SecondarySlime"));
        }
        this.invalidateGeneticsCache();
        this.resetLocomotion();
    }

    @Override
    public void remove(@NotNull RemovalReason reason) {
        this.feeding.abort();
        super.remove(reason);
    }

    @Override
    public void die(@NotNull DamageSource source) {
        this.feeding.abort();
        super.die(source);
    }

    @SuppressWarnings("DataFlowIssue")
    public boolean canStackWith(AbstractSlimeEntity other) {
        if (other == this || !this.isAlive() || !other.isAlive()) return false;
        if (this.feeding().isEating() || other.feeding().isEating()) return false;
        if (this.getLocomotion() == LocomotionType.ROLL || other.getLocomotion() == LocomotionType.ROLL) return false;
        int towerHeight = 1;
        Entity current = this;
        while (current.isPassenger()) {
            current = current.getVehicle();
            towerHeight++;
        }
        return towerHeight < 4;
    }

    public void dismantleTower() {
        if (this.isVehicle()) {
            for (Entity passenger : this.getPassengers()) {
                passenger.stopRiding();
                double angle = this.random.nextDouble() * Math.PI * 2;
                passenger.setDeltaMovement(Math.cos(angle) * 0.25D, 0.35D, Math.sin(angle) * 0.25D);
                passenger.hasImpulse = true;
                if (passenger instanceof AbstractSlimeEntity slimePassenger)
                    slimePassenger.animations().play("squash");
            }
            this.animations().play("squash");
//            this.playSound(this.getSquishSound(), 1.0F, 1.2F);
        }
        if (this.isPassenger()) this.stopRiding();
    }

    public LocomotionType getLocomotion() {
        int ordinal = this.entityData.get(DATA_LOCOMOTION);
        LocomotionType[] values = LocomotionType.values();
        if (ordinal < 0 || ordinal >= values.length) return this.slimeType().baseLocomotion();
        return values[ordinal];
    }

    public void setLocomotion(LocomotionType locomotion) {
        if (locomotion == LocomotionType.ROLL)
            this.dismantleTower();
        if (locomotion == LocomotionType.CRAWL || this.slimeType().canUse(locomotion)) {
            this.entityData.set(DATA_LOCOMOTION, locomotion.ordinal());
            boolean isFlattened = locomotion.isCrawler() || locomotion == LocomotionType.ROLL;
            this.setPose(isFlattened ? Pose.CROUCHING : Pose.STANDING);
            this.refreshDimensions();
        }
    }

    public void resetLocomotion() {
        this.setLocomotion(this.slimeType().baseLocomotion());
    }

    public boolean isCrawling() {
        return getLocomotion().isCrawler();
    }

    public void setCrawling(boolean crawling) {
        if (crawling) {
            setLocomotion(LocomotionType.CRAWL);
        } else if (getLocomotion() == LocomotionType.CRAWL) {
            resetLocomotion();
        }
    }

    public SlimeGenetics getGenetics() {
        String primStr = this.entityData.get(DATA_PRIMARY);
        String secStr = this.entityData.get(DATA_SECONDARY);

        ResourceLocation prim = ResourceLocation.tryParse(primStr);
        if (prim == null) prim = ModSlimes.PINK.type().getId();

        ResourceLocation sec = secStr.isEmpty() ? null : ResourceLocation.tryParse(secStr);
        return new SlimeGenetics(prim, sec);
    }

    public void setGenetics(@NotNull SlimeGenetics genetics) {
        this.entityData.set(DATA_PRIMARY, genetics.primary().toString());
        this.entityData.set(DATA_SECONDARY, genetics.secondary() != null ? genetics.secondary().toString() : "");
        this.invalidateGeneticsCache();
        this.refreshDimensions();
    }

    public boolean isLargo() {
        return this.getGenetics().isLargo();
    }

    public SlimeType primaryType() {
        this.ensureGeneticsCache();
        return this.primaryCache;
    }

    public Optional<SlimeType> secondaryType() {
        this.ensureGeneticsCache();
        return Optional.ofNullable(this.secondaryCache);
    }

    public SlimeType slimeType() {
        return primaryType();
    }

    public int getCombinedDietFlags() {
        int flags = this.primaryType().dietFlags();
        if (this.secondaryType().isPresent()) {
            flags |= this.secondaryType().get().dietFlags();
        }
        return flags;
    }

    public List<SlimeType.Product> getAllProducts() {
        List<SlimeType.Product> products = new ArrayList<>(this.primaryType().products());
        this.secondaryType().ifPresent(sec -> products.addAll(sec.products()));
        return products;
    }

    @Override
    protected @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pose) {
        EntityDimensions base = super.getDefaultDimensions(pose);
        LocomotionType current = this.getLocomotion();

        if (this.isLargo()) {
            base = base.scale(1.53F, 1.53F);
        }

        if (current.isCrawler() || pose == Pose.CROUCHING)
            return base.scale(1.25F, 0.45F);

        if (current == LocomotionType.ROLL)
            return base.scale(0.85F, 0.85F);

        return base;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        this.animations.register(controllers);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public static AttributeSupplier.@NotNull Builder createAttributes(@NotNull SlimeType type) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, type.health())
                .add(Attributes.MOVEMENT_SPEED, type.speed())
                .add(Attributes.ATTACK_DAMAGE, type.attackDamage())
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }
}