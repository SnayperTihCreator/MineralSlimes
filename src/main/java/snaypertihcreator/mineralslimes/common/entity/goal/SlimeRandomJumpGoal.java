package snaypertihcreator.mineralslimes.common.entity.goal;

import net.minecraft.world.entity.ai.goal.Goal;
import snaypertihcreator.mineralslimes.common.entity.slime.SlimeMoveControl;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;

import java.util.EnumSet;

public class SlimeRandomJumpGoal extends Goal {
    private final AbstractSlimeEntity slime;
    private float chosenYaw;
    private int nextHopDelay;

    public SlimeRandomJumpGoal(AbstractSlimeEntity slime) {
        this.slime = slime;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return !this.slime.feeding().isEating() && this.slime.onGround();
    }

    @Override
    public void tick() {
        if (--this.nextHopDelay <= 0) {
            this.nextHopDelay = 40 + this.slime.getRandom().nextInt(60);
            this.chosenYaw = this.slime.getRandom().nextFloat() * 360.0F;

            if (this.slime.getLocomotion().isCrawler()) {
                double rad = Math.toRadians(this.chosenYaw);
                double targetX = this.slime.getX() - Math.sin(rad) * 3.0;
                double targetZ = this.slime.getZ() + Math.cos(rad) * 3.0;
                this.slime.getMoveControl().setWantedPosition(targetX, this.slime.getY(), targetZ, 0.5D);
            } else {
                ((SlimeMoveControl) this.slime.getMoveControl()).setDirection(this.chosenYaw);
                this.slime.getMoveControl().setWantedPosition(
                        this.slime.getX() - Math.sin(Math.toRadians(this.chosenYaw)),
                        this.slime.getY(),
                        this.slime.getZ() + Math.cos(Math.toRadians(this.chosenYaw)),
                        1.0D
                );
            }
        }
    }
}