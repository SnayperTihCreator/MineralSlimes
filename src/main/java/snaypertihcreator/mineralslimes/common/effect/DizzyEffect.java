package snaypertihcreator.mineralslimes.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;

public final class DizzyEffect extends MobEffect {
    public DizzyEffect() {
        super(MobEffectCategory.HARMFUL, 0x9B59B6);
        addAttributeModifier(
                Attributes.MOVEMENT_SPEED,
                MineralSlimes.modLoc("dizzy_speed"),
                -1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
        addAttributeModifier(
                Attributes.ATTACK_DAMAGE,
                MineralSlimes.modLoc("dizzy_damage"),
                -1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        entity.resetFallDistance();
        if (entity instanceof Mob mob && mob.getTarget() != null) {
            mob.setTarget(null);
        }
        return true;
    }
}

