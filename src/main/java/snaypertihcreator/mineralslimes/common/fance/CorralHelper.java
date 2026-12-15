package snaypertihcreator.mineralslimes.common.fance;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.blockentity.CorralBlockEntity;
import snaypertihcreator.mineralslimes.common.blockentity.InductorBlockEntity;
import snaypertihcreator.mineralslimes.common.blocks.CorralBlock;
import snaypertihcreator.mineralslimes.common.blocks.InductorBlock;
import snaypertihcreator.mineralslimes.common.blocks.ModBlocks;

import java.util.*;

public final class CorralHelper {
    public static final int MAX_STRUCTURE = 256;
    private static final Direction[] SCAN_DIRECTIONS = {Direction.UP, Direction.DOWN};

    private static final double SEARCH_RADIUS = 24.0;
    private static final double SEARCH_RADIUS_SQR = SEARCH_RADIUS * SEARCH_RADIUS;
    private static final int MAX_CYCLE_VERTICES = 16;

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

        if (isConvertibleFence(state)) {
            if (structure.size() >= MAX_STRUCTURE) return;
            convertFenceToCorral(level, pos, false);
            structure.add(pos);
            queue.add(pos);
        } else if (state.getBlock() instanceof CorralBlock
                && level.getBlockEntity(pos) instanceof CorralBlockEntity corral
                && (corral.getControllerPos() == null || rootPos.equals(corral.getControllerPos()))) {
            structure.add(pos);
            queue.add(pos);
        }
    }

    public static boolean isChargedColumn(@NotNull Level level, @NotNull BlockPos pos) {
        BlockPos cursor = pos.above();
        while (cursor.getY() <= level.getMaxBuildHeight()) {
            BlockState state = level.getBlockState(cursor);
            if (state.getBlock() instanceof InductorBlock) return true;
            Block block = state.getBlock();
            if (!(block instanceof CorralBlock) && !isConvertibleFence(state)) return false;
            cursor = cursor.above();
        }
        return false;
    }

    public static void scheduleColumnRescanIfCharged(Level level, BlockPos pos) {
        if (!isChargedColumn(level, pos)) return;
        BlockPos top = pos;
        while (!(level.getBlockState(top.above()).getBlock() instanceof InductorBlock)) top = top.above();
        scheduleRescan(level, top);
    }

    public static void dissolve(@NotNull Level level, BlockPos rootPos) {
        if (!(level.getBlockEntity(rootPos) instanceof CorralBlockEntity root)) return;

        Set<BlockPos> old = root.getStructure();
        if (old != null) for (BlockPos pos : old) if (level.getBlockEntity(pos) instanceof CorralBlockEntity corral)
            corral.setControllerPos(null);
        root.setStructure(null);
        root.setControllerPos(null);
    }

    @SuppressWarnings("ExtractMethodRecommender")
    public static boolean isInsideCorral(@NotNull Level level, Vec3 entityPos) {
        if (level.isClientSide) return false;

        Set<BlockPos> loaded = InductorBlockEntity.getLoadedInductors(level);
        if (loaded.size() < 3) return false;

        List<InductorBlockEntity> nearby = new ArrayList<>();
        for (BlockPos pos : loaded) {
            double dx = (pos.getX() + 0.5) - entityPos.x;
            double dz = (pos.getZ() + 0.5) - entityPos.z;
            if (dx * dx + dz * dz <= SEARCH_RADIUS_SQR) {
                if (level.getBlockEntity(pos) instanceof InductorBlockEntity ind) {
                    int h = InductorBlockEntity.columnHeight(level, pos);
                    double yMin = pos.getY() - h - 0.5;
                    double yMax = pos.getY() + 2.5;
                    if (entityPos.y >= yMin && entityPos.y <= yMax) nearby.add(ind);
                }
            }
        }

        if (nearby.size() < 3) return false;

        Set<BlockPos> nearbyPositions = new HashSet<>();
        for (InductorBlockEntity ind : nearby) nearbyPositions.add(ind.getBlockPos());

        Map<BlockPos, List<BlockPos>> adj = new HashMap<>();
        for (InductorBlockEntity ind : nearby) {
            List<BlockPos> validNeighbors = new ArrayList<>();
            for (BlockPos neighbor : ind.getNeighbors())
                if (nearbyPositions.contains(neighbor)) validNeighbors.add(neighbor);
            adj.put(ind.getBlockPos(), validNeighbors);
        }

        return hasEnclosingCycle(entityPos, adj);
    }

    private static boolean hasEnclosingCycle(Vec3 point, @NotNull Map<BlockPos, List<BlockPos>> adj) {
        List<BlockPos> path = new ArrayList<>();
        Set<BlockPos> inPath = new HashSet<>();

        for (BlockPos start : adj.keySet()) {
            path.clear();
            inPath.clear();
            if (dfsFindCycle(start, start, null, path, inPath, adj, point, 0)) return true;
        }
        return false;
    }

    private static boolean dfsFindCycle(BlockPos start, BlockPos current, BlockPos parent,
            List<BlockPos> path, Set<BlockPos> inPath, Map<BlockPos, List<BlockPos>> adj, Vec3 point, int depth) {
        if (depth > MAX_CYCLE_VERTICES) return false;

        path.add(current);
        inPath.add(current);

        List<BlockPos> neighbors = adj.get(current);
        if (neighbors != null) {
            for (BlockPos next : neighbors) {
                if (next.equals(parent)) continue;

                if (next.equals(start) && path.size() >= 3) {
                    if (isPointInPolygon(point.x, point.z, path)) return true;
                } else if (!inPath.contains(next) && next.compareTo(start) > 0) {
                    if (dfsFindCycle(start, next, current, path, inPath, adj, point, depth + 1))
                        return true;
                }
            }
        }

        inPath.remove(current);
        path.removeLast();
        return false;
    }

    private static boolean isPointInPolygon(double px, double pz, @NotNull List<BlockPos> polygon) {
        boolean inside = false;
        int n = polygon.size();
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = polygon.get(i).getX() + 0.5D;
            double zi = polygon.get(i).getZ() + 0.5D;
            double xj = polygon.get(j).getX() + 0.5D;
            double zj = polygon.get(j).getZ() + 0.5D;

            boolean intersect = ((zi > pz) != (zj > pz)) && (px < (xj - xi) * (pz - zi) / (zj - zi) + xi);
            if (intersect) inside = !inside;
        }
        return inside;
    }
}