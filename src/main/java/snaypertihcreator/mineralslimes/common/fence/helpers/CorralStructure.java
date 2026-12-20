package snaypertihcreator.mineralslimes.common.fence.helpers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.blockentity.CorralBlockEntity;
import snaypertihcreator.mineralslimes.common.blocks.CorralBlock;
import snaypertihcreator.mineralslimes.common.blocks.InductorBlock;
import snaypertihcreator.mineralslimes.common.blocks.ModBlocks;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public final class CorralStructure {
    public static final int MAX_STRUCTURE = 256;
    private static final Direction[] SCAN_DIRECTIONS = {Direction.UP, Direction.DOWN};

    private CorralStructure() {}

    public static void scheduleRescan(@NotNull Level level, BlockPos rootPos) {
        level.scheduleTick(rootPos, ModBlocks.CORRAL.get(), 2);
    }

    public static void onScheduledTick(@NotNull Level level, BlockPos rootPos) {
        if (!(level.getBlockEntity(rootPos) instanceof CorralBlockEntity root)) return;
        if (!root.isStructureRoot()) return;

        if (!(level.getBlockState(rootPos.above()).getBlock() instanceof InductorBlock)) {
            dissolve(level, rootPos);
            return;
        }
        rescan(level, rootPos);
    }

    public static void rescan(@NotNull Level level, @NotNull BlockPos rootPos) {
        if (!(level.getBlockState(rootPos.above()).getBlock() instanceof InductorBlock)) return;
        if (!(level.getBlockState(rootPos).getBlock() instanceof CorralBlock)) return;
        if (!(level.getBlockEntity(rootPos) instanceof CorralBlockEntity root)) return;

        Set<BlockPos> structure = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        structure.add(rootPos);
        queue.add(rootPos);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (Direction dir : SCAN_DIRECTIONS) {
                tryAbsorb(level, structure, queue, rootPos, current.relative(dir));
            }
        }

        for (BlockPos pos : structure)
            if (level.getBlockEntity(pos) instanceof CorralBlockEntity corral && !rootPos.equals(corral.getControllerPos()))
                corral.setControllerPos(rootPos);

        Set<BlockPos> old = root.getStructure();
        if (old != null) for (BlockPos pos : old)
            if (!structure.contains(pos) && level.getBlockEntity(pos) instanceof CorralBlockEntity orphan && rootPos.equals(orphan.getControllerPos()))
                orphan.setControllerPos(null);

        root.setStructure(structure);
    }

    private static void tryAbsorb(Level level, @NotNull Set<BlockPos> structure, Queue<BlockPos> queue, BlockPos rootPos, BlockPos pos) {
        if (structure.contains(pos)) return;

        BlockState state = level.getBlockState(pos);

        if (CorralHelper.isConvertibleFence(state)) {
            if (structure.size() >= MAX_STRUCTURE) return;
            CorralHelper.convertFenceToCorral(level, pos, false);
            structure.add(pos);
            queue.add(pos);
        } else if (state.getBlock() instanceof CorralBlock
                && level.getBlockEntity(pos) instanceof CorralBlockEntity corral
                && (corral.getControllerPos() == null || rootPos.equals(corral.getControllerPos()))) {
            structure.add(pos);
            queue.add(pos);
        }
    }

    public static void dissolve(@NotNull Level level, BlockPos rootPos) {
        if (!(level.getBlockEntity(rootPos) instanceof CorralBlockEntity root)) return;

        Set<BlockPos> old = root.getStructure();
        if (old != null) for (BlockPos pos : old) if (level.getBlockEntity(pos) instanceof CorralBlockEntity corral)
            corral.setControllerPos(null);
        root.setStructure(null);
        root.setControllerPos(null);
    }
}
