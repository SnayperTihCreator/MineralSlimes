package snaypertihcreator.mineralslimes.common.fence.helpers;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.blockentity.CorralBlockEntity;
import snaypertihcreator.mineralslimes.common.blocks.CorralBlock;
import snaypertihcreator.mineralslimes.common.blocks.ModBlocks;

public final class CorralHelper {

    private CorralHelper() {}

    public static boolean isConvertibleFence(@NotNull BlockState state) {
        if (state.getBlock() instanceof CorralBlock) return false;
        return state.is(BlockTags.FENCES) || state.getBlock() instanceof WallBlock;
    }

    public static BlockState makeCorralState(@NotNull BlockState fenceState) {
        BlockState corral = ModBlocks.CORRAL.get().defaultBlockState();
        if (fenceState.hasProperty(BlockStateProperties.WATERLOGGED)
                && fenceState.getValue(BlockStateProperties.WATERLOGGED)) {
            corral = corral.setValue(BlockStateProperties.WATERLOGGED, true);
        }
        return corral;
    }

    @Nullable
    public static CorralBlockEntity convertFenceToCorral(@NotNull Level level, BlockPos pos, boolean playSound) {
        BlockState fence = level.getBlockState(pos);
        if (!isConvertibleFence(fence)) return null;

        level.setBlock(pos, makeCorralState(fence), Block.UPDATE_ALL);

        CorralBlockEntity corral = level.getBlockEntity(pos) instanceof CorralBlockEntity be ? be : null;
        if (corral != null) corral.setStoredFence(fence.getBlock());

        if (playSound && !level.isClientSide) {
            level.playSound(null, pos, fence.getSoundType(level, pos, null).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return corral;
    }

}