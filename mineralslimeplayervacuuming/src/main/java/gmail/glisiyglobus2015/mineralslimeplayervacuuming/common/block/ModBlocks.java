package gmail.glisiyglobus2015.mineralslimeplayervacuuming.common.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import gmail.glisiyglobus2015.mineralslimeplayervacuuming.common.item.ModItems;

import java.util.function.Supplier;

import gmail.glisiyglobus2015.mineralslimeplayervacuuming.MineralSlimePlayerVacuuming;

public final class ModBlocks {
				private ModBlocks() {}

				public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MineralSlimePlayerVacuuming.MODID);
				
				public static final DeferredBlock<Block> PLAYER_SLOT = registerBlock(
            "player_slot_block", () ->
                    new PlayerSlotBlock(BlockBehaviour.Properties.of()
                            .strength(1.5F, 3600000.0F)
														.pushReaction(PushReaction.BLOCK)
                            .sound(SoundType.STONE)));

				private static <T extends Block> DeferredBlock<T> registerBlock(String name, Supplier<T> block) {
								DeferredBlock<T> toReturn = BLOCKS.register(name, block);
								registerBlockItem(name, toReturn);
								return toReturn;
				}

				private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block) {
								ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
				}

				public static void register(IEventBus eventBus){
								BLOCKS.register(eventBus);
				}

}
