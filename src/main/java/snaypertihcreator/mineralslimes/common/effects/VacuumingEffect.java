package snaypertihcreator.mineralslimes.common.effects;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

public class VacuumingEffect extends MobEffect {
    public static final ResourceLocation LOC_SPEED = modLoc("vacuuming_speed");
    public static final ResourceLocation LOC_DAMAGE = modLoc("vacuuming_damage");

    public VacuumingEffect(){
        super(MobEffectCategory.HARMFUL, 0x9B59B6);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, LOC_SPEED, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, LOC_DAMAGE, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        entity.resetFallDistance();
        if (entity instanceof Mob mob) {
            if (mob.getTarget() != null) mob.setTarget(null);
            mob.getNavigation().stop();
        }

        if (entity instanceof AbstractSlimeEntity slime) if (slime.isPassenger()) slime.stopRiding();
        return true;
    }
}
