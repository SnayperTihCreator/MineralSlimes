package gmail.glisiyglobus2015.mineralslimeplayervacuuming.common.item;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import gmail.glisiyglobus2015.mineralslimeplayervacuuming.MineralSlimePlayerVacuuming;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MineralSlimePlayerVacuuming.MODID);

    public static void register(IEventBus eventBus) {
				ITEMS.register(eventBus);
    }

}
