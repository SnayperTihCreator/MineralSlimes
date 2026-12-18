package snaypertihcreator.mineralslimes.common.vakpak.inventory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.DeferredUpgradeType;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.VakPakVacuumContext;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.*;

import static snaypertihcreator.mineralslimes.MineralSlimes.LOGGER;
import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

public final class VakPakSlotType {
    private static final Map<ResourceLocation, VakPakSlotType> REGISTRY = new LinkedHashMap<>();

    public interface EntitySlotFactory {
        boolean canCreate(Entity entity, UpgradesLikes.VakPakUpgradesView upgrades);
        @Nullable VakPakSlot create(Entity entity, UpgradesLikes.VakPakUpgradesView upgrades);
    }

    public static final EntitySlotFactory ENTITY_UNDEFINE = new EntitySlotFactory() {
        @Override public boolean canCreate(Entity entity, UpgradesLikes.VakPakUpgradesView upgrades) { return false; }
        @Override public @Nullable VakPakSlot create(Entity entity, UpgradesLikes.VakPakUpgradesView upgrades) { return null; }
    };

    public interface BlockSlotFactory {
        @SuppressWarnings("BooleanMethodIsAlwaysInverted")
        boolean canCreate(BlockState state, UpgradesLikes.VakPakUpgradesView upgrades);
        @Nullable VakPakSlot create(VakPakVacuumContext context);
    }

    public static final BlockSlotFactory BLOCK_UNDEFINE = new BlockSlotFactory() {
        @Override public boolean canCreate(BlockState state, UpgradesLikes.VakPakUpgradesView upgrades) { return false; }
        @Override public @Nullable VakPakSlot create(VakPakVacuumContext context) { return null; }
    };

    private final EntitySlotFactory entitySlotFactory;
    private final BlockSlotFactory blockSlotFactory;

    private final ResourceLocation id;
    private final Supplier<MapCodec<? extends VakPakSlot>> codec;

    @Nullable
    private final DeferredUpgradeType holderUpgradeType;
    private final Supplier<VakPakSlot> emptyFactory;


    private VakPakSlotType(
            ResourceLocation id, Supplier<MapCodec<? extends VakPakSlot>> codecSupplier,
            EntitySlotFactory entitySlotFactory, BlockSlotFactory blockSlotFactory,
            @Nullable DeferredUpgradeType holderUpgradeType, Supplier<VakPakSlot> emptyFactory
    ) {
        this.id = id;
        this.codec = codecSupplier;
        this.entitySlotFactory = entitySlotFactory;
        this.blockSlotFactory = blockSlotFactory;
        this.holderUpgradeType = holderUpgradeType;
        this.emptyFactory = emptyFactory;
    }

    public static @NotNull VakPakSlotType register(
            ResourceLocation id, Supplier<MapCodec<? extends VakPakSlot>> codecSupplier,
            EntitySlotFactory entitySlotFactory, BlockSlotFactory blockSlotFactory,
            Supplier<VakPakSlot> emptyFactory) {
        return register(id, codecSupplier, entitySlotFactory, blockSlotFactory, null, emptyFactory);
    }

    public static @NotNull VakPakSlotType register(
            ResourceLocation id, Supplier<MapCodec<? extends VakPakSlot>> codecSupplier,
            EntitySlotFactory entitySlotFactory, BlockSlotFactory blockSlotFactory,
            @Nullable DeferredUpgradeType holderUpgradeType, Supplier<VakPakSlot> emptyFactory
    ) {
        VakPakSlotType type = new VakPakSlotType(id, codecSupplier, entitySlotFactory, blockSlotFactory,
                holderUpgradeType, emptyFactory);
        if (REGISTRY.putIfAbsent(id, type) != null)
            throw new IllegalStateException("Duplicate VakPakSlotType: " + id);
        return type;
    }

    @Contract(pure = true)
    public static @NotNull Collection<VakPakSlotType> allTypes() {
        return REGISTRY.values();
    }

    public static VakPakSlotType byId(ResourceLocation id) {
        VakPakSlotType type = REGISTRY.get(id);
        if (type == null) {
            LOGGER.warn("Unknown VakPakSlotType {}, falling back to EMPTY", id);
            return EMPTY;
        }
        return type;
    }

    public ResourceLocation getId() { return id; }
    public MapCodec<? extends VakPakSlot> getCodec() { return codec.get(); }

    public EntitySlotFactory asEntity(){ return entitySlotFactory; }
    public BlockSlotFactory asBlock(){ return blockSlotFactory; }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean canCreateWith(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        return holderUpgradeType == null || (upgrades != null && upgrades.level(holderUpgradeType) > 0);
    }

    public VakPakSlot createEmptySlot() {
        return emptyFactory.get();
    }
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean isDedicatedZone() { return holderUpgradeType != null; }

    public static final Codec<VakPakSlotType> CODEC = ResourceLocation.CODEC.xmap(VakPakSlotType::byId, VakPakSlotType::getId);

    public static final VakPakSlotType EMPTY = register(
            modLoc("empty"), () -> VakPakSlotEmpty.CODEC,
            ENTITY_UNDEFINE, BLOCK_UNDEFINE,
            () -> VakPakSlotEmpty.INSTANCE
    );

    public static final VakPakSlotType ITEM = register(
            modLoc("item"), () -> VakPakSlotItem.CODEC,
            VakPakSlotItem.FACTORY, BLOCK_UNDEFINE,
            VakPakSlotItem::new
    );

    public static final VakPakSlotType ENTITY = register(
            modLoc("entity"), () -> VakPakSlotEntity.CODEC,
            VakPakSlotEntity.FACTORY, BLOCK_UNDEFINE,
            VakPakSlotEntity::new
    );

    public static final VakPakSlotType WATER = register(
            modLoc("water"), () -> VakPakSlotWater.CODEC,
            ENTITY_UNDEFINE, VakPakSlotWater.FACTORY,
            ModUpgradeTypes.LIQUID_SLOT, VakPakSlotWater::new
    );

    public static final VakPakSlotType SPIDER = register(
            modLoc("spider"), () -> VakPakSlotSpider.CODEC,
            VakPakSlotSpider.FACTORY, BLOCK_UNDEFINE,
            ModUpgradeTypes.SAFE_VACUUMING, VakPakSlotSpider::new
    );
    public static final VakPakSlotType EVERYENTITY = register(
            modLoc("everyentity"), () -> VakPakSlotEveryEntity.CODEC,
            VakPakSlotEveryEntity.FACTORY, BLOCK_UNDEFINE,
            ModUpgradeTypes.STRONG_VACUUMING, VakPakSlotEveryEntity::new
    );
}
