package snaypertihcreator.mineralslimes.common.entity.goal;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import snaypertihcreator.mineralslimes.common.slime.LocomotionType;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

public class SlimeRollGoal extends Goal {
    private static final int CHECK_INTERVAL = 60;
    private static final double HIT_INFLATE = 0.5D;

    private final AbstractSlimeEntity slime;
    private final int maxRollDuration;
    private final Set<LivingEntity> alreadyHit = new HashSet<>();

    private Vec3 rollDirection = Vec3.ZERO;
    private int rollTicks;
    private int cooldown;
    private int bounceCount;

    public SlimeRollGoal(AbstractSlimeEntity slime, int duration) {
        this.slime = slime;
        this.maxRollDuration = duration;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (slime.feeding().isEating()) return false;
        if (!slime.onGround()) return false;
        if (!slime.slimeType().canUse(LocomotionType.ROLL)) return false;

        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        cooldown = CHECK_INTERVAL;

        boolean agitated = slime.vitals().isAgitated();
        float rollChance = agitated ? 0.70F : 0.15F;
        if (slime.getRandom().nextFloat() > rollChance) return false;

        if (agitated) {
            Player target = slime.level().getNearestPlayer(slime, 12.0D);
            if (target != null) {
                Vec3 toPlayer = target.position().subtract(slime.position());
                this.rollDirection = new Vec3(toPlayer.x, 0, toPlayer.z).normalize();
            } else this.rollDirection = pickForwardDir();
        } else this.rollDirection = pickForwardDir();

        return this.rollDirection.lengthSqr() > 0.001D;
    }

    @Override
    public boolean canContinueToUse() {
        if (slime.feeding().isEating()) return false;
        return this.rollTicks < this.maxRollDuration && this.bounceCount < 3;
    }

    @Override
    public void start() {
        this.rollTicks = 0;
        this.bounceCount = 0;
        this.alreadyHit.clear();
        this.slime.getNavigation().stop();
        this.slime.setLocomotion(LocomotionType.ROLL);
        this.updateFacing();
    }

    @Override
    public void stop() {
        this.slime.resetLocomotion();
        this.alreadyHit.clear();
        this.rollDirection = Vec3.ZERO;
        this.cooldown = 80 + slime.getRandom().nextInt(60);
    }

    private @NotNull Vec3 pickForwardDir() {
        float angle = slime.getYRot() + (slime.getRandom().nextFloat() - 0.5F) * 60.0F;
        double rad = Math.toRadians(angle);
        return new Vec3(-Math.sin(rad), 0, Math.cos(rad)).normalize();
    }

    private void updateFacing() {
        if (this.rollDirection.lengthSqr() < 1.0E-4D) return;
        float targetYaw = (float)(Mth.atan2(this.rollDirection.z, this.rollDirection.x) * (180.0D / Math.PI)) - 90.0F;
        this.slime.setYRot(targetYaw);
        this.slime.yBodyRot = targetYaw;
        this.slime.yHeadRot = targetYaw;
    }

    @Override
    public void tick() {
        this.rollTicks++;
        double speed = this.slime.slimeType().speed() * 2.8D * this.slime.vitals().getSpeedMultiplier();
        Vec3 vel = this.rollDirection.scale(speed);
        this.slime.setDeltaMovement(vel.x, this.slime.getDeltaMovement().y, vel.z);
        this.slime.hasImpulse = true;

        this.updateFacing();

        if (this.slime.horizontalCollision && this.rollTicks > 5) {
            this.bounceCount++;
            this.rollDirection = this.rollDirection.scale(-0.85D).add((slime.getRandom().nextDouble() - 0.5) * 0.2,
                    0,
                    (slime.getRandom().nextDouble() - 0.5) * 0.2
            ).normalize();
            this.updateFacing();
            this.slime.animations().play("squash");
        }

        double damage = this.slime.slimeType().attackDamage();
        for (LivingEntity victim : this.slime.level().getEntitiesOfClass(
                LivingEntity.class,
                this.slime.getBoundingBox().inflate(HIT_INFLATE),
                e -> e != this.slime && !(e instanceof AbstractSlimeEntity)
        )) {
            if (victim.hurtTime > 0 || !this.alreadyHit.add(victim)) continue;
            float damageScale = (float) (damage * (1.0D + (this.slime.vitals().getAgitation() * 0.5D)));
            victim.hurt(this.slime.damageSources().mobAttack(this.slime), damageScale);
            Vec3 knock = this.rollDirection.scale(0.8D).add(0, 0.35D, 0);
            victim.setDeltaMovement(victim.getDeltaMovement().add(knock));
            victim.hurtMarked = true;
        }
    }
}