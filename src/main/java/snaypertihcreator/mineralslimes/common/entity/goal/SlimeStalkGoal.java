package snaypertihcreator.mineralslimes.common.entity.goal;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.phys.Vec3;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import snaypertihcreator.mineralslimes.common.slime.Diet;
import snaypertihcreator.mineralslimes.common.slime.LocomotionType;

import java.util.EnumSet;
import java.util.List;

public class SlimeStalkGoal extends Goal {
    private enum State { STALK, WIGGLE, POUNCE, RECOVER }

    private final AbstractSlimeEntity slime;
    private LivingEntity target;
    private State state = State.STALK;

    private int stateTicks = 0;
    private int pounceAirTicks = 0;

    private static final double MIN_STALK_DIST_SQ = 6.25D;
    private static final double MAX_STALK_DIST_SQ = 144.0D;

    public SlimeStalkGoal(AbstractSlimeEntity slime) {
        this.slime = slime;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.slime.feeding().isEating()) return false;
        if (!this.slime.slimeType().canUse(LocomotionType.STALK)) return false;
        if (!this.slime.onGround()) return false;

        this.target = findHuntTarget();
        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.target == null || !this.target.isAlive()) return false;
        if (this.slime.feeding().isEating()) return false;
        return this.state != State.RECOVER;
    }

    @Override
    public void start() {
        this.state = State.STALK;
        this.stateTicks = 0;
        this.pounceAirTicks = 0;

        this.slime.setLocomotion(LocomotionType.STALK);
    }

    @Override
    public void stop() {
        this.slime.resetLocomotion();
        this.slime.setCrawling(false);
        this.target = null;
        this.state = State.STALK;
        this.stateTicks = 0;
    }

    @Override
    public void tick() {
        if (this.target == null) return;

        this.slime.getLookControl().setLookAt(this.target, 40.0F, 40.0F);
        this.stateTicks++;

        double distSq = this.slime.distanceToSqr(this.target);

        switch (this.state) {
            case STALK -> tickStalking(distSq);
            case WIGGLE -> tickWiggling();
            case POUNCE -> tickPouncing(distSq);
            case RECOVER -> { if (this.stateTicks >= 10) this.stop(); }
        }
    }

    private void tickStalking(double distSq) {
        this.slime.setCrawling(true);

        double crawlSpeed = 0.45D * this.slime.vitals().getSpeedMultiplier();
        this.slime.getMoveControl().setWantedPosition(this.target.getX(), this.target.getY(), this.target.getZ(), crawlSpeed);
        if (distSq <= MIN_STALK_DIST_SQ || this.stateTicks > 120) {
            this.state = State.WIGGLE;
            this.stateTicks = 0;

            this.slime.getNavigation().stop();
            this.slime.setDeltaMovement(0, this.slime.getDeltaMovement().y, 0);

            this.slime.animations().play("wiggle");
        }
    }

    private void tickWiggling() {
        Vec3 vel = this.slime.getDeltaMovement();
        this.slime.setDeltaMovement(0, Math.min(0, vel.y), 0);
        if (this.stateTicks >= 25) {
            this.state = State.POUNCE;
            this.stateTicks = 0;
            this.pounceAirTicks = 0;
            launchPounce();
        }
    }

    private void launchPounce() {
        this.slime.setLocomotion(LocomotionType.POUNCE);
        Vec3 toTarget = this.target.position().subtract(this.slime.position());
        Vec3 horizontal = new Vec3(toTarget.x, 0, toTarget.z).normalize();

        double power = 0.85D * this.slime.vitals().getSpeedMultiplier();
        double vertical = 0.42D;

        this.slime.setDeltaMovement(horizontal.x * power, vertical, horizontal.z * power);
        this.slime.hasImpulse = true;

        this.slime.animations().play("pounce");
//        this.slime.playSound(this.slime.getSquishSound(), 1.2F, 0.8F);
    }

    private void tickPouncing(double distSq) {
        this.pounceAirTicks++;

        if (distSq <= 2.25D) {
            strikeTarget();
            this.state = State.RECOVER;
            this.stateTicks = 0;
            return;
        }


        if (this.slime.onGround() && this.pounceAirTicks > 4) {
            if (distSq <= 3.0D) strikeTarget();
            else this.slime.animations().play("squash");
            this.state = State.RECOVER;
            this.stateTicks = 0;
        }

        if (this.pounceAirTicks > 40) {
            this.state = State.RECOVER;
            this.stateTicks = 0;
        }
    }


    private void strikeTarget() {
        if (this.target == null || !this.target.isAlive()) return;

        if (this.slime.vitals().isHungry() && !this.slime.feeding().isTakenByOther(this.target)) {
            this.slime.feeding().tryStart(this.target);
        } else {
            this.target.hurt(this.slime.damageSources().mobAttack(this.slime),
                    (float) this.slime.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
            this.target.knockback(0.5D, this.slime.getX() - this.target.getX(), this.slime.getZ() - this.target.getZ());
        }
    }


    private LivingEntity findHuntTarget() {
        LivingEntity attackTarget = this.slime.getTarget();
        if (isValidPrey(attackTarget)) return attackTarget;

        if (Diet.hasFlag(this.slime.slimeType().dietFlags(), Diet.MEAT)) {
            List<LivingEntity> preys = this.slime.level().getEntitiesOfClass(
                    LivingEntity.class,
                    this.slime.getBoundingBox().inflate(this.slime.slimeType().searchRadius()),
                    this::isValidPrey
            );

            if (!preys.isEmpty()) {
                preys.sort((a, b) -> Double.compare(this.slime.distanceToSqr(a), this.slime.distanceToSqr(b)));
                return preys.getFirst();
            }
        }
        return null;
    }

    private boolean isValidPrey(LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == this.slime) return false;
        if (entity instanceof Chicken) {
            double distSq = this.slime.distanceToSqr(entity);
            return distSq >= MIN_STALK_DIST_SQ && distSq <= MAX_STALK_DIST_SQ && !this.slime.feeding().isTakenByOther(entity);
        }
        return false;
    }
}