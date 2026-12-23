package snaypertihcreator.mineralslimes.common.effects;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import snaypertihcreator.mineralslimes.MineralSlimes;

public final class ModEffects {
    private ModEffects() {}

    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, MineralSlimes.MODID);

    public static final DeferredHolder<MobEffect, VacuumingEffect> VACUUMING =
            MOB_EFFECTS.register("vacuuming", VacuumingEffect::new);
}
