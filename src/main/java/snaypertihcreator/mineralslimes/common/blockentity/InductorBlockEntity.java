package snaypertihcreator.mineralslimes.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.blocks.CorralBlock;
import snaypertihcreator.mineralslimes.common.blocks.InductorBlock;
import snaypertihcreator.mineralslimes.common.fence.FencePart;
import snaypertihcreator.mineralslimes.common.fence.helpers.FPartGeo;
import snaypertihcreator.mineralslimes.common.fence.parts.EmitterPart;
import snaypertihcreator.mineralslimes.common.items.VakPakItem;
import snaypertihcreator.mineralslimes.common.math.OBB;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class InductorBlockEntity extends CorralBlockEntity {
    public static final int MAX_FIELD_RANGE = 8;
    public static final int MAX_COLUMN_SCAN = 16;
    public static final float FACE_TOLERANCE = FPartGeo.STEP; // Допуск угла
    public static final double WALL_HEIGHT = 0.95;
    private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED_INDUCTORS = new ConcurrentHashMap<>();

    public record EmitterRef(BlockPos pos, float angle) {}

    private final Set<BlockPos> neighbors = new HashSet<>();
    private final Map<BlockPos, OBB> activeWalls = new HashMap<>();;

    private boolean fieldDirty = false;
    private boolean scannedOnce = false;

    public InductorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntity.INDUCTOR_BE.get(), pos, state);
    }

    public Set<BlockPos> getNeighbors() {
        return Collections.unmodifiableSet(neighbors);
    }

    @SuppressWarnings("unused")
    public Collection<OBB> getActiveWalls() {
        return activeWalls.values();
    }

    @Nullable
    public OBB getWallTo(BlockPos other) {
        return activeWalls.get(other);
    }

    public void serverTick(@NotNull ServerLevel level) {
        long t = level.getGameTime() + Math.floorMod(getBlockPos().hashCode(), 20L);
        if (!scannedOnce) {
            scannedOnce = true;
            fieldDirty = true;
        }
        if (fieldDirty) {
            fieldDirty = false;
            rebuildLinks(level);
        } else if (t % 100L == 0L) {
            validateLinks(level);
        }
        applyWallCollision(level);
    }

    public void markFieldDirty() {
        fieldDirty = true;
        activeWalls.clear();
        setChanged();
    }

    public static void markColumnFieldDirty(@NotNull Level level, BlockPos anyPosOfColumn) {
        if (level.isClientSide) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(anyPosOfColumn.getX(), anyPosOfColumn.getY(), anyPosOfColumn.getZ());
        for (int i = 0; i <= MAX_COLUMN_SCAN; i++) {
            if (level.getBlockEntity(m) instanceof InductorBlockEntity ind) {
                ind.markFieldDirty();
                return;
            }
            if (!(level.getBlockState(m).getBlock() instanceof CorralBlock)) return;
            m.move(Direction.UP);
        }
    }

    private void rebuildLinks(ServerLevel level) {
        boolean changed = false;
        List<EmitterRef> mine = collectEmitters(level, getBlockPos());

        for (BlockPos other : List.copyOf(neighbors)) {
            if (!canLink(level, other, mine)) {
                removeEdge(level, other);
                changed = true;
            }
        }

        for (BlockPos ind : inductorsAround(level)) {
            if (ind.equals(getBlockPos()) || neighbors.contains(ind)) continue;
            if (canLink(level, ind, mine)) {
                addEdge(level, ind);
                changed = true;
            }
        }

        rebuildWallCache(level);
        if (changed) syncToClient();
    }

    private void validateLinks(ServerLevel level) {
        if (neighbors.isEmpty()) return;
        List<EmitterRef> mine = collectEmitters(level, getBlockPos());
        boolean changed = false;
        for (BlockPos other : List.copyOf(neighbors)) {
            if (!canLink(level, other, mine)) {
                removeEdge(level, other);
                changed = true;
            }
        }
        if (changed) {
            rebuildWallCache(level);
            syncToClient();
        }
    }

    public void rebuildWallCache(Level level) {
        activeWalls.clear();
        for (BlockPos other : neighbors) {
            OBB wall = calculateWall(level, other);
            if (wall != null) {
                activeWalls.put(other, wall);
            }
        }
    }

    @Nullable
    private OBB calculateWall(Level level, BlockPos otherInd) {
        List<EmitterRef> mine = collectEmitters(level, getBlockPos());
        if (!(level.getBlockEntity(otherInd) instanceof InductorBlockEntity other)) return null;
        List<EmitterRef> theirs = other.collectEmitters(level, otherInd);

        EmitterRef myEmitter = null;
        EmitterRef theirEmitter = null;

        for (EmitterRef e : mine) {
            for (EmitterRef f : theirs) {
                if (e.pos().getY() == getBlockPos().getY() && f.pos().getY() == otherInd.getY() && faceEachOther(e, f)) {
                    myEmitter = e;
                    theirEmitter = f;
                    break;
                }
            }
            if (myEmitter != null) break;
        }

        Vec3 start = myEmitter != null ? anchor(myEmitter.pos(), myEmitter.angle()) : Vec3.atCenterOf(getBlockPos());
        Vec3 end = theirEmitter != null ? anchor(theirEmitter.pos(), theirEmitter.angle()) : Vec3.atCenterOf(otherInd);

        double h = columnHeight(level, getBlockPos());
        double y0 = getBlockPos().getY() - h;
        double y1 = y0 + (h + 1) * WALL_HEIGHT;

        return OBB.create(start, end, y0, y1);
    }

    private boolean canLink(@NotNull ServerLevel level, BlockPos otherInd, List<EmitterRef> mine) {
        if (!(level.getBlockEntity(otherInd) instanceof InductorBlockEntity other)) return false;

        int h = columnHeight(level);
        if (other.columnHeight(level) != h) return false;

        if (distSqr(getBlockPos(), otherInd) > (double) MAX_FIELD_RANGE * MAX_FIELD_RANGE) return false;

        List<EmitterRef> theirs = other.collectEmitters(level, otherInd);
        if (mine.isEmpty() || theirs.isEmpty()) return false;

        int yTop = getBlockPos().getY();
        int yBottom = yTop - h;

        for (int y = yBottom; y <= yTop; y++) {
            boolean layerMatched = false;
            for (EmitterRef e : mine) {
                if (e.pos().getY() != y) continue;
                for (EmitterRef f : theirs) {
                    if (f.pos().getY() != y) continue;

                    if (faceEachOther(e, f) && pathClear(level, e.pos(), f.pos())) {
                        layerMatched = true;
                        break;
                    }
                }
                if (layerMatched) break;
            }
            if (!layerMatched) return false;
        }

        return true;
    }

    private @NotNull List<BlockPos> inductorsAround(ServerLevel level) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int originX = getBlockPos().getX();
        int originY = getBlockPos().getY();
        int originZ = getBlockPos().getZ();

        for (int dx = -MAX_FIELD_RANGE; dx <= MAX_FIELD_RANGE; dx++) {
            for (int dz = -MAX_FIELD_RANGE; dz <= MAX_FIELD_RANGE; dz++) {
                if (dx == 0 && dz == 0) continue;
                if (dx * dx + dz * dz > MAX_FIELD_RANGE * MAX_FIELD_RANGE) continue;
                int targetX = originX + dx;
                int targetZ = originZ + dz;

                m.set(targetX, originY, targetZ);
                if (!level.isLoaded(m)) continue;

                for (int dy = -MAX_COLUMN_SCAN; dy <= MAX_COLUMN_SCAN; dy++) {
                    int y = originY + dy;
                    if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) continue;

                    m.set(targetX, y, targetZ);
                    if (level.getBlockState(m).getBlock() instanceof InductorBlock) {
                        out.add(m.immutable());
                    }
                }
            }
        }
        return out;
    }

    private void addEdge(@NotNull ServerLevel level, @NotNull BlockPos other) {
        neighbors.add(other.immutable());
        if (level.getBlockEntity(other) instanceof InductorBlockEntity o) {
            o.neighbors.add(getBlockPos().immutable());
            o.rebuildWallCache(level);
            o.syncToClient();
        }
        setChanged();
    }

    private void removeEdge(@NotNull ServerLevel level, BlockPos other) {
        neighbors.remove(other);
        if (level.getBlockEntity(other) instanceof InductorBlockEntity o) {
            o.neighbors.remove(getBlockPos());
            o.rebuildWallCache(level);
            o.syncToClient();
        }
        setChanged();
    }

    public static @NotNull Set<BlockPos> getLoadedInductors(@NotNull Level level) {
        Set<BlockPos> set = LOADED_INDUCTORS.get(level.dimension());
        return set != null ? set : Collections.emptySet();
    }

    public static @NotNull Vec3 anchor(@NotNull BlockPos pos, float angleDeg) {
        Vec3 dir = FPartGeo.facing(angleDeg);
        return new Vec3(
                pos.getX() + 0.5 + dir.x * EmitterPart.ATTACHED_RADIUS,
                pos.getY() + 0.5,
                pos.getZ() + 0.5 + dir.z * EmitterPart.ATTACHED_RADIUS
        );
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean faceEachOther(@NotNull EmitterRef a, @NotNull EmitterRef b) {
        Vec3 pa = anchor(a.pos(), a.angle());
        Vec3 pb = anchor(b.pos(), b.angle());
        Vec3 toB = new Vec3(pb.x - pa.x, 0, pb.z - pa.z);
        if (toB.lengthSqr() < 0.25) return false;
        toB = toB.normalize();

        double cosTol = Math.cos(Math.toRadians(FACE_TOLERANCE));
        Vec3 dirA = FPartGeo.facing(a.angle());
        Vec3 dirB = FPartGeo.facing(b.angle());

        if (dirA.x * toB.x + dirA.z * toB.z < cosTol) return false;
        return dirB.x * -toB.x + dirB.z * -toB.z >= cosTol;
    }

    private @NotNull List<EmitterRef> collectEmitters(@NotNull Level level, BlockPos indPos) {
        List<EmitterRef> out = new ArrayList<>();
        if (level.getBlockEntity(indPos) instanceof CorralBlockEntity self) {
            for (FencePart part : self.getParts()) {
                if (part instanceof EmitterPart ep) {
                    out.add(new EmitterRef(indPos.immutable(), ep.getAngle()));
                }
            }
        }
        BlockPos cursor = indPos.below();
        for (int i = 0; i < MAX_COLUMN_SCAN && cursor.getY() >= level.getMinBuildHeight(); i++) {
            if (!(level.getBlockState(cursor).getBlock() instanceof CorralBlock)) break;
            if (level.getBlockEntity(cursor) instanceof CorralBlockEntity corral) {
                for (FencePart part : corral.getParts()) {
                    if (part instanceof EmitterPart ep) {
                        out.add(new EmitterRef(cursor.immutable(), ep.getAngle()));
                    }
                }
            }
            cursor = cursor.below();
        }
        return out;
    }

    public static int columnHeight(Level level, @NotNull BlockPos top) {
        int h = 0;
        BlockPos cursor = top.below();
        for (int i = 0; i < MAX_COLUMN_SCAN && cursor.getY() >= level.getMinBuildHeight(); i++) {
            if (!(level.getBlockState(cursor).getBlock() instanceof CorralBlock)) break;
            h++;
            cursor = cursor.below();
        }
        return h;
    }

    private int columnHeight(Level level) {
        return columnHeight(level, getBlockPos());
    }

    private static boolean pathClear(ServerLevel level, BlockPos from, BlockPos to) {
        Vec3 a = Vec3.atCenterOf(from);
        Vec3 b = Vec3.atCenterOf(to);
        Vec3 dir = b.subtract(a);
        double dist = dir.length();
        if (dist < 0.01) return false;
        dir = dir.scale(1.0 / dist);
        for (double d = 0.6; d < dist - 0.3; d += 0.5) {
            Vec3 p = a.add(dir.scale(d));
            BlockPos pos = BlockPos.containing(p.x, p.y, p.z);
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();
            if (block instanceof CorralBlock || block instanceof InductorBlock) continue;
            if (!state.isAir() && !state.getCollisionShape(level, pos).isEmpty()) return false;
        }
        return true;
    }

    private static double distSqr(@NotNull BlockPos a, @NotNull BlockPos b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    private void applyWallCollision(ServerLevel level) {
        if (activeWalls.isEmpty()) return;

        long gameTime = level.getGameTime();

        for (var entry : activeWalls.entrySet()) {
            BlockPos other = entry.getKey();
            if (getBlockPos().compareTo(other) >= 0) continue;

            OBB wall = entry.getValue();

            long wallId = getBlockPos().asLong() ^ (other.asLong() * 31L);

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, wall.boundingBox())) {
                if (e instanceof Mob) {
                    if (VakPakItem.canPassWall(e, wallId, gameTime)) continue;
                    wall.collide(e);
                }
            }
        }
    }

    public void saveFieldData(CompoundTag tag) {
        ListTag list = new ListTag();
        for (BlockPos p : neighbors) {
            CompoundTag c = new CompoundTag();
            c.putLong("I", p.asLong());
            list.add(c);
        }
        tag.put("FieldNeighbors", list);
    }

    public void loadFieldData(@NotNull CompoundTag tag) {
        neighbors.clear();
        ListTag list = tag.getList("FieldNeighbors", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            neighbors.add(BlockPos.of(list.getCompound(i).getLong("I")));
        }
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveFieldData(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        saveFieldData(tag);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        loadFieldData(tag);
    }

    @Override
    public void onDataPacket(@NotNull Connection net, @NotNull ClientboundBlockEntityDataPacket pkt, HolderLookup.@NotNull Provider provider) {
        super.onDataPacket(net, pkt, provider);
        if (this.level != null && this.level.isClientSide) {
            rebuildWallCache(this.level);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide)
            LOADED_INDUCTORS.computeIfAbsent(this.level.dimension(),
                    k -> ConcurrentHashMap.newKeySet()).add(this.worldPosition.immutable());
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && !this.level.isClientSide) {
            Set<BlockPos> set = LOADED_INDUCTORS.get(this.level.dimension());
            if (set != null) set.remove(this.worldPosition);
        }
    }
}