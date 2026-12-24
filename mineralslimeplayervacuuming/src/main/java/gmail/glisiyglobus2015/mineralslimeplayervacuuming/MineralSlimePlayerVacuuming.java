package gmail.glisiyglobus2015.mineralslimeplayervacuuming;

import gmail.glisiyglobus2015.mineralslimeplayervacuuming.common.block.ModBlocks;
import gmail.glisiyglobus2015.mineralslimeplayervacuuming.common.item.ModItems;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(MineralSlimePlayerVacuuming.MODID)
public class MineralSlimePlayerVacuuming {
				public static final String MODID = "mineralslimeplayervacuuming";
				public static final Logger LOGGER = LogUtils.getLogger();

				public MineralSlimePlayerVacuuming(IEventBus modEventBus, ModContainer container){
								ModBlocks.BLOCKS.register(modEventBus);
								ModItems.ITEMS.register(modEventBus);
				}


}
