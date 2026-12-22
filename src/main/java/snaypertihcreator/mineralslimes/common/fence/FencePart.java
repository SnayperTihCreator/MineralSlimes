package snaypertihcreator.mineralslimes.common.fence;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.blockentity.CorralBlockEntity;
import snaypertihcreator.mineralslimes.common.fence.helpers.FPartGeo;
import snaypertihcreator.mineralslimes.common.registries.ModRegistries;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.VPVacuumContext;

@SuppressWarnings("unused")
public abstract class FencePart {
    protected final CorralBlockEntity host;
    protected float angle;

    protected FencePart(CorralBlockEntity host, float angle) {
        this.host = host;
        this.angle = FPartGeo.normalizeAngle(angle);
    }

    @NotNull
    public abstract FencePartType<?> getType();
    public abstract VoxelShape getShape();

    @Nullable
    public BlockState getDisplayState() { return null; }
    public float getAttachedRadius() { return 0.0F; }
    @SuppressWarnings("unused")
    public CorralBlockEntity getHost() { return host; }
    public float getAngle() { return angle; }
    public void setAngle(float angle) {
        float a = FPartGeo.normalizeAngle(angle);
        if (Math.abs(CorralBlockEntity.angleDiff(a, this.angle)) < 0.01F) return;
        this.angle = a;
        host.syncToClient();
    }
    public ResourceLocation getModelId() { return getType().modelId(); }

    public void tick(){}
    public void onAttached(){}
    public void onRemoved(){}
    public void onVakPakVacuum(VPVacuumContext ctx) {}

    public InteractionResult onUse(Level level, Player player, InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    public CompoundTag saveData(HolderLookup.Provider registries, CompoundTag tag) { return tag; }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("type", getType().getId().toString());
        tag.putFloat("angle", angle);
        return saveData(registries, tag);
    }

    public void loadData(HolderLookup.Provider registries, CompoundTag tag){}

    @Nullable
    public static FencePart load(CorralBlockEntity host, HolderLookup.Provider registries, @NotNull CompoundTag tag){
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("type"));
        FencePartType<?> type = id == null ? null : ModRegistries.Registries.FENCE_PART_TYPES.get(id);
        if (type == null) {
            MineralSlimes.LOGGER.warn("Skipping fence part with unknown type '{}'", tag.getString("type"));
            return null;
        }

        FencePart part = type.create(host, readAngle(tag));
        part.loadData(registries, tag);
        return part;
    }

    private static float readAngle(@NotNull CompoundTag tag) {
        if (tag.contains("angle")) return tag.getFloat("angle");
        return FPartGeo.CENTER;
    }

}
