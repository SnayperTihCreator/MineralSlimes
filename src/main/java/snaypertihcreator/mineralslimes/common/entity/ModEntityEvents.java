package snaypertihcreator.mineralslimes.common.entity;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;

@EventBusSubscriber(modid = MineralSlimes.MODID)
public class ModEntityEvents {
    @SubscribeEvent
    public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        for (var slime : ModSlimes.all())
            event.put(slime.entityType(), AbstractSlimeEntity.createAttributes(slime.slimeType()).build());
    }
}
