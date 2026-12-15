package snaypertihcreator.mineralslimes.common.entity.goal;

import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;

import java.util.EnumSet;
import java.util.List;

public class SlimeStackGoal extends Goal {
    private final AbstractSlimeEntity slime;
    private AbstractSlimeEntity baseSlime;
    private int cooldown = 100;

    public SlimeStackGoal(AbstractSlimeEntity slime) {
        this.slime = slime;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.slime.isPassenger() || this.slime.isVehicle()) return false;
        if (this.slime.feeding().isEating()) return false;
        if (!this.slime.onGround()) return false;

        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        this.cooldown = 120 + this.slime.getRandom().nextInt(100);

        float stackChance = this.slime.vitals().isHungry() ? 0.40F : 0.15F;
        if (this.slime.getRandom().nextFloat() > stackChance) return false;

        this.baseSlime = findBaseSlime();
        return this.baseSlime != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.baseSlime != null && this.baseSlime.isAlive()
                && !this.slime.isPassenger()
                && this.slime.canStackWith(this.baseSlime);
    }

    @Override
    public void tick() {
        if (this.baseSlime == null) return;

        this.slime.getLookControl().setLookAt(this.baseSlime, 30.0F, 30.0F);
        double distSq = this.slime.distanceToSqr(this.baseSlime);

        if (distSq <= 1.5D) {
            this.slime.startRiding(this.baseSlime, true);
            this.slime.animations().play("squash");
            this.baseSlime.animations().play("squash");
//            this.slime.playSound(this.slime.getSquishSound(), 1.0F, 1.4F);
            this.baseSlime = null;
        } else {
            this.slime.getMoveControl().setWantedPosition(this.baseSlime.getX(), this.baseSlime.getY(),
                    this.baseSlime.getZ(), 1.0D);
        }
    }

    @Override
    public void stop() {
        this.baseSlime = null;
    }

    private @Nullable AbstractSlimeEntity findBaseSlime() {
        List<AbstractSlimeEntity> nearby = this.slime.level().getEntitiesOfClass(
                AbstractSlimeEntity.class,
                this.slime.getBoundingBox().inflate(5.0D),
                other -> other != this.slime && other.onGround() && this.slime.canStackWith(other)
        );

        if (nearby.isEmpty()) return null;
        return nearby.get(this.slime.getRandom().nextInt(nearby.size()));
    }
}