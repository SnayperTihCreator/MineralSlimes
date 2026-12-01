package snaypertihcreator.mineralslimes.common.vakpak.inventory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.DeferredUpgradeType;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.VakPakVacuumContext;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static snaypertihcreator.mineralslimes.MineralSlimes.LOGGER;
import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

public final class VakPakSlotType {
    private static final Map<ResourceLocation, VakPakSlotType> REGISTRY = new ConcurrentHashMap<>();

    private final Predicate<Entity> entityFactoryTester;
    private final Function<Entity, VakPakSlot> entityFactory;

    private final Predicate<BlockState> blockFactoryTester;
    private final Function<VakPakVacuumContext, VakPakSlot> blockFactory;

    private final ResourceLocation id;
    private final Supplier<MapCodec<? extends VakPakSlot>> codec;

    @Nullable
    private final DeferredUpgradeType holderUpgradeType;
    private final Supplier<VakPakSlot> emptyFactory;

    private final Function<UpgradesLikes.VakPakUpgradesView, Integer> capacity;


    private VakPakSlotType(
            ResourceLocation id, Supplier<MapCodec<? extends VakPakSlot>> codecSupplier,
            Predicate<Entity> entityFactoryTester, Function<Entity, VakPakSlot> entityFactory,
            Predicate<BlockState> blockFactoryTester, Function<VakPakVacuumContext, VakPakSlot> blockFactory,
            @Nullable DeferredUpgradeType holderUpgradeType, Supplier<VakPakSlot> emptyFactory,
            Function<UpgradesLikes.VakPakUpgradesView, Integer> capacity
    ) {
        this.id = id;
        this.codec = codecSupplier;
        this.entityFactoryTester = entityFactoryTester;
        this.entityFactory = entityFactory;
        this.blockFactoryTester = blockFactoryTester;
        this.blockFactory = blockFactory;
        this.holderUpgradeType = holderUpgradeType;
        this.emptyFactory = emptyFactory;
        this.capacity = capacity;
    }

    public static VakPakSlotType register(
            ResourceLocation id, Supplier<MapCodec<? extends VakPakSlot>> codecSupplier,
            Predicate<Entity> entityFactoryTester, Function<Entity, VakPakSlot> entityFactory,
            Predicate<BlockState> blockFactoryTester, Function<VakPakVacuumContext, VakPakSlot> blockFactory,
            Supplier<VakPakSlot> emptyFactory, Function<UpgradesLikes.VakPakUpgradesView, Integer> capacity
    ) {
        return register(id, codecSupplier, entityFactoryTester, entityFactory,
                blockFactoryTester, blockFactory, null, emptyFactory, capacity);
    }

    public static VakPakSlotType register(
            ResourceLocation id, Supplier<MapCodec<? extends VakPakSlot>> codecSupplier,
            Predicate<Entity> entityFactoryTester, Function<Entity, VakPakSlot> entityFactory,
            Predicate<BlockState> blockFactoryTester, Function<VakPakVacuumContext, VakPakSlot> blockFactory,
            @Nullable DeferredUpgradeType holderUpgradeType,  Supplier<VakPakSlot> emptyFactory,
            Function<UpgradesLikes.VakPakUpgradesView, Integer> capacity
    ) {
        VakPakSlotType type = new VakPakSlotType(id, codecSupplier, entityFactoryTester, entityFactory,
                blockFactoryTester, blockFactory, holderUpgradeType, emptyFactory, capacity);
        if (REGISTRY.putIfAbsent(id, type) != null)
            throw new IllegalStateException("Duplicate VakPakSlotType: " + id);
        return type;
    }

    public static Collection<VakPakSlotType> allTypes() {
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

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean canCreateFromEntity(Entity e) { return entityFactoryTester.test(e); }
    public VakPakSlot createFromEntity(Entity e) { return entityFactory.apply(e); }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean canCreateFromBlock(BlockState s) { return blockFactoryTester.test(s); }
    public VakPakSlot createFromBlock(VakPakVacuumContext ctx) { return blockFactory.apply(ctx); }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean canCreateWith(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        return holderUpgradeType == null || (upgrades != null && upgrades.level(holderUpgradeType) > 0);
    }

    public VakPakSlot createEmptySlot() {
        return emptyFactory.get();
    }
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean isDedicatedZone() { return holderUpgradeType != null; }
    public int getCapacity(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) { return capacity.apply(upgrades); }

    public static final Codec<VakPakSlotType> CODEC = ResourceLocation.CODEC.xmap(VakPakSlotType::byId, VakPakSlotType::getId);

    public static final VakPakSlotType EMPTY = register(
            modLoc("empty"), () -> VakPakSlotEmpty.CODEC,
            VakPakSlotEmpty::canCreateFromEntity, VakPakSlotEmpty::createFromEntity,
            VakPakSlotEmpty::canCreateFromBlock, VakPakSlotEmpty::createFromBlock,
            () -> VakPakSlotEmpty.INSTANCE, VakPakSlotEmpty::capacity
    );

    public static final VakPakSlotType ITEM = register(
            modLoc("item"), () -> VakPakSlotItem.CODEC,
            VakPakSlotItem::canCreateFromEntity, VakPakSlotItem::createFromEntity,
            VakPakSlotItem::canCreateFromBlock, VakPakSlotItem::createFromBlock,
            VakPakSlotItem::new, VakPakSlotItem::capacity
    );

    public static final VakPakSlotType ENTITY = register(
            modLoc("entity"), () -> VakPakSlotEntity.CODEC,
            VakPakSlotEntity::canCreateFromEntity, VakPakSlotEntity::createFromEntity,
            VakPakSlotEntity::canCreateFromBlock, VakPakSlotEntity::createFromBlock,
            VakPakSlotEntity::new, VakPakSlotEntity::capacity
    );

    public static final VakPakSlotType WATER = register(
            modLoc("water"), () -> VakPakSlotWater.CODEC,
            VakPakSlotWater::canCreateFromEntity, VakPakSlotWater::createFromEntity,
            VakPakSlotWater::canCreateFromBlock, VakPakSlotWater::createFromBlock,
            ModUpgradeTypes.LIQUID_SLOT, VakPakSlotWater::new,  VakPakSlotWater::capacity
    );
}
