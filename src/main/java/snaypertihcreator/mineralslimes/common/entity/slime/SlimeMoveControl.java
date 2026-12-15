package snaypertihcreator.mineralslimes.common.entity.slime;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import snaypertihcreator.mineralslimes.common.slime.LocomotionType;

public class SlimeMoveControl extends MoveControl {
    private final AbstractSlimeEntity slime;
    private float targetYaw;
    private int jumpDelay;
    private int prepareTicks = 0;
    private boolean isPreparingJump = false;

    private static final int SQUASH_ANTICIPATION_TICKS = 4;

    public SlimeMoveControl(AbstractSlimeEntity entity) {
        super(entity);
        this.slime = entity;
        this.targetYaw = entity.getYRot();
    }

    public void setDirection(float yRot) {
        this.targetYaw = yRot;
    }

    @Override
    public void tick() {
        if (this.slime.feeding().isEating()) {
            this.operation = Operation.WAIT;
            this.slime.setZza(0.0F);
            this.isPreparingJump = false;
            this.prepareTicks = 0;
            return;
        }

        LocomotionType loco = this.slime.getLocomotion();

        if (loco.isAirborne()) {
            tickFlyLocomotion();
            return;
        }

        if (this.operation != Operation.MOVE_TO) {
            this.slime.setZza(0.0F);
            this.isPreparingJump = false;
            return;
        }

        double dx = this.wantedX - this.slime.getX();
        double dz = this.wantedZ - this.slime.getZ();
        double distSq = dx * dx + dz * dz;

        float targetAngle = (float) (Mth.atan2(dz, dx) * (180.0F / (float) Math.PI)) - 90.0F;
        this.slime.setYRot(this.rotlerp(this.slime.getYRot(), targetAngle, 30.0F));
        this.slime.yHeadRot = this.slime.getYRot();
        this.slime.yBodyRot = this.slime.getYRot();


        if (loco.isCrawler() || loco.isGlider() || this.slime.isCrawling()) {
            tickCrawlLocomotion(loco, distSq);
            return;
        }

        if (loco == LocomotionType.ROLL) return;
        tickJumpLocomotion(loco, distSq);
    }

    private void tickCrawlLocomotion(LocomotionType loco, double distSq) {
        if (distSq < 0.25D) {
            this.operation = Operation.WAIT;
            return;
        }

        if (this.slime.onGround() || this.slime.isInWater()) {
            double baseSpeed = loco.isCrawler() ? loco.forwardImpulse() : 0.25D;
            double speed = this.speedModifier * baseSpeed * this.slime.vitals().getSpeedMultiplier();

            float rad = this.slime.getYRot() * ((float) Math.PI / 180.0F);
            double vx = -Mth.sin(rad) * speed;
            double vz = Mth.cos(rad) * speed;

            Vec3 vel = this.slime.getDeltaMovement();
            this.slime.setDeltaMovement(vx, vel.y, vz);
        }
    }

    private void tickJumpLocomotion(LocomotionType loco, double distSq) {
        if (!this.slime.onGround() && !this.slime.isInWater()) return;
        if (distSq < 0.6D) {
            this.operation = Operation.WAIT;
            return;
        }

        if (this.jumpDelay-- > 0) return;

        int baseDelay = Math.max(1, loco.hopCooldown() * 4);
        this.jumpDelay = (int) (baseDelay * this.slime.vitals().getJumpDelayMultiplier());

        double forwardSpeed = loco.forwardImpulse() * this.speedModifier * this.slime.vitals().getSpeedMultiplier();
        float rad = this.slime.getYRot() * ((float) Math.PI / 180.0F);

        double pushX = -Mth.sin(rad) * forwardSpeed;
        double pushZ = Mth.cos(rad) * forwardSpeed;
        double pushY = loco.jumpVelocity();

        this.slime.setDeltaMovement(pushX, pushY, pushZ);
        this.slime.hasImpulse = true;

        // Звук прыжка
//        this.slime.playSound(this.slime.getSquishSound(), 0.8F, 1.0F);
    }

    private void tickFlyLocomotion() {
        if (this.operation != Operation.MOVE_TO) {
            Vec3 vel = this.slime.getDeltaMovement();
            this.slime.setDeltaMovement(vel.x * 0.8, Math.sin(this.slime.tickCount * 0.1) * 0.02, vel.z * 0.8);
            return;
        }

        double dx = this.wantedX - this.slime.getX();
        double dy = this.wantedY - this.slime.getY();
        double dz = this.wantedZ - this.slime.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (dist < 0.3D) {
            this.operation = Operation.WAIT;
            return;
        }

        float targetAngle = (float) (Mth.atan2(dz, dx) * (180.0F / (float) Math.PI)) - 90.0F;
        this.slime.setYRot(this.rotlerp(this.slime.getYRot(), targetAngle, 20.0F));
        this.slime.yHeadRot = this.slime.getYRot();
        this.slime.yBodyRot = this.slime.getYRot();

        double speed = 0.22D * this.speedModifier * this.slime.vitals().getSpeedMultiplier();
        Vec3 flyVec = new Vec3(dx / dist, dy / dist, dz / dist).scale(speed);

        this.slime.setDeltaMovement(flyVec);
    }
}