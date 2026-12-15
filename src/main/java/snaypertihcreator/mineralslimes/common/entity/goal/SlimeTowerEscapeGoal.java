package snaypertihcreator.mineralslimes.common.entity.goal;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;

import java.util.EnumSet;

public class SlimeTowerEscapeGoal extends Goal {
    private final AbstractSlimeEntity slime;
    private int rideTicks = 0;

    public SlimeTowerEscapeGoal(AbstractSlimeEntity slime) {
        this.slime = slime;
        this.setFlags(EnumSet.of(Flag.JUMP, Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.slime.isPassenger() && !this.slime.isVehicle() && this.slime.getVehicle() instanceof AbstractSlimeEntity;
    }

    @Override
    public void start() {
        this.rideTicks = 0;
    }

    @Override
    public void tick() {
        this.rideTicks++;
        if (this.rideTicks >= 60 + this.slime.getRandom().nextInt(40)) {
            this.slime.stopRiding();
            float angle = this.slime.getYRot() * ((float) Math.PI / 180.0F);
            double forward = 0.35D;
            double pushX = -Math.sin(angle) * forward;
            double pushZ = Math.cos(angle) * forward;
            double jumpY = 0.65D;

            this.slime.setDeltaMovement(pushX, jumpY, pushZ);
            this.slime.hasImpulse = true;
            this.slime.animations().play("squash");
//            this.slime.playSound(this.slime.getSquishSound(), 1.0F, 1.5F);
            this.rideTicks = 0;
        }
    }
}