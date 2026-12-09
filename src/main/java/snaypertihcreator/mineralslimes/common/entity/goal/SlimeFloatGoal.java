package snaypertihcreator.mineralslimes.common.entity.goal;

import net.minecraft.world.entity.ai.goal.Goal;
import net.neoforged.neoforge.common.NeoForgeMod;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;

import java.util.EnumSet;

public class SlimeFloatGoal extends Goal {
    private final AbstractSlimeEntity slime;

    public SlimeFloatGoal(AbstractSlimeEntity slime) {
        this.slime = slime;
        this.setFlags(EnumSet.of(Flag.JUMP));
        slime.getNavigation().setCanFloat(true);
    }

    @Override
    public boolean canUse() {
        double waterHeight = this.slime.getFluidTypeHeight(NeoForgeMod.WATER_TYPE.value());
        if (waterHeight > 0.0D)
            return true;
        if (this.slime.fireImmune()) {
            double lavaHeight = this.slime.getFluidTypeHeight(NeoForgeMod.LAVA_TYPE.value());
            return lavaHeight > 0.0D;
        }
        return false;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        double waterHeight = this.slime.getFluidTypeHeight(NeoForgeMod.WATER_TYPE.value());
        double lavaHeight = this.slime.fireImmune()
                ? this.slime.getFluidTypeHeight(NeoForgeMod.LAVA_TYPE.value())
                : 0.0D;
        if (waterHeight > 0.3D || lavaHeight > 0.3D || this.slime.getRandom().nextFloat() < 0.8F) {
            this.slime.getJumpControl().jump();
        }
    }
}