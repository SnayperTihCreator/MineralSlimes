package gmail.glisiyglobus2015.mineralslimeplayervacuuming.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public class PlayerSlotBlock extends Block{

				public PlayerSlotBlock(BlockBehaviour.Properties properties) {
								super(properties);
				}

				@Override 
				public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {

								this.playerWillDestroy(level, pos, state, player);

								if (level instanceof ServerLevel serverLevel && !player.isCreative()) {

												ItemStack tool = player.getMainHandItem();
												BlockEntity blockEntity = level.getBlockEntity(pos);

												Block.dropResources(state, serverLevel, pos, blockEntity, player, tool);

												if (tool.isDamageableItem()) {
																tool.hurtAndBreak(1, serverLevel, player, item -> {});
												}
												player.awardStat(Stats.BLOCK_MINED.get(this));
								}
								
								if (player.isCreative()) {
												return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
								}

								return false;
				}

}
