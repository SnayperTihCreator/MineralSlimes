package snaypertihcreator.mineralslimes.common.entity;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnmodifiableView;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.entity.slimes.*;
import snaypertihcreator.mineralslimes.common.items.ModItems;
import snaypertihcreator.mineralslimes.common.registries.ModRegistries;
import snaypertihcreator.mineralslimes.common.slime.Diet;
import snaypertihcreator.mineralslimes.common.slime.LocomotionType;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;

import java.util.*;
import java.util.function.Consumer;

import static snaypertihcreator.mineralslimes.common.entity.ModEntities.ENTITY_TYPES;

public final class ModSlimes {
    private ModSlimes() {}

    public static final DeferredRegister<SlimeType> SLIME_TYPE =
            DeferredRegister.create(ModRegistries.Keys.SLIME_TYPE, MineralSlimes.MODID);
    private static final List<Entry<?>> SLIMES = new ArrayList<>();

    public record Entry<T extends AbstractSlimeEntity>(
            DeferredHolder<SlimeType, SlimeType> type,
            DeferredHolder<EntityType<?>, EntityType<T>> entity,
            DeferredItem<Item> icon,
            boolean defaultRender
    ) {
        public @NotNull SlimeType slimeType() { return type.value(); }
        public @NotNull EntityType<T> entityType() { return entity.value(); }
        public @NotNull Item iconEntity() { return icon.value(); }
    }

    public static <T extends AbstractSlimeEntity> @NotNull Entry<T> register(String name, int priority, int tint, EntityType.EntityFactory<T> factory, Consumer<SlimeType.Builder> config, boolean defaultRender) {
        SlimeType type = buildType(name, priority, tint, config);
        DeferredHolder<SlimeType, SlimeType> typeHolder = SLIME_TYPE.register(name, () -> type);
        DeferredItem<Item> icon = ModItems.ITEMS.registerSimpleItem("%s_slime_icon".formatted(name));

        DeferredHolder<EntityType<?>, EntityType<T>> entityHolder =
                ENTITY_TYPES.register(name + "_slime", () -> EntityType.Builder
                        .of(factory, MobCategory.CREATURE)
                        .sized(type.width(), type.height())
                        .clientTrackingRange(10)
                        .build(name + "_slime"));
        var entry = new Entry<>(typeHolder, entityHolder, icon, defaultRender);
        SLIMES.add(entry);
        return entry;
    }

    public static <T extends AbstractSlimeEntity> @NotNull Entry<T> register(String name, int priority, int tint, EntityType.EntityFactory<T> factory, Consumer<SlimeType.Builder> config) {
        return register(name, priority, tint, factory, config, true);
    }

    public static @NotNull @UnmodifiableView List<Entry<?>> all() {
        return Collections.unmodifiableList(SLIMES);
    }
    public static @NotNull Optional<Entry<?>> find(EntityType<?> entity) {
        return SLIMES.stream().filter(e -> e.entity().get() == entity).findFirst();
    }
    @SuppressWarnings("unused")
    public static @NotNull SlimeType slimeTypeOf(EntityType<?> entity) {
        return find(entity).map(Entry::slimeType)
                .orElseThrow(() -> new IllegalStateException("No SlimeType for " + entity));
    }
    public static Optional<Item> iconOf(EntityType<?> entity) {
        return find(entity).map(Entry::iconEntity);
    }
    private static @NotNull SlimeType buildType(String name, int priority, int tint, @NotNull Consumer<SlimeType.Builder> config) {
        SlimeType.Builder b = SlimeType.builder(name, priority, tint);
        config.accept(b);
        return b.build();
    }

    public static @NotNull Optional<Entry<?>> find(ResourceLocation id) {
        return SLIMES.stream().filter(entry -> entry.type().getId().equals(id)).findFirst();
    }

    public static Optional<Entry<?>> find(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? Optional.empty() : find(location);
    }

    public static final Entry<PinkSlimeEntity> PINK = register("pink", 1, 0xFFFF4D8D, PinkSlimeEntity::new, b -> b
            .diet(Diet.of(Diet.MEAT, Diet.FRUIT, Diet.VEGGIE))
            .products(new SlimeType.Product(ModItems.PINK_PLORT, 1))
    );

    public static final Entry<QuantumSlimeEntity> QUANTUM = register("quantum", 2, 0xFFD4EE3E, QuantumSlimeEntity::new, b -> b
                    .diet(Diet.of(Diet.FRUIT))
                    .baseLocomotion(LocomotionType.QUANTUM)
                    .products(new SlimeType.Product(ModItems.QUANTUM_PLORT, 1))
                    .likeFood(() -> ModItems.PHASE_LEMON.get())
                    .customMoodAll().usedUnionCustom()
            , false
    );

    public static final Entry<RockySlimeEntity> ROCKY = register("rocky", 3, 0xFF4A82A6, RockySlimeEntity::new, b -> b
            .diet(Diet.of(Diet.VEGGIE))
            .likeFood(() -> Items.BEETROOT)
            .products(new SlimeType.Product(ModItems.ROCKY_PLORT, 1))
            .addAbility(LocomotionType.ROLL)
    );

    public static final Entry<TubbySlimeEntity> TUBBY = register("tubby", 4, 0xFFB0B8C2, TubbySlimeEntity::new, b -> b
            .diet(Diet.of(Diet.MEAT))
            .products(new SlimeType.Product(ModItems.TUBBY_PLORT, 1))
            .addAbility(LocomotionType.STALK, LocomotionType.POUNCE)
            .customMood("feral", "angry", "happy").usedUnionCustom()
            .legacyRender(false)
    );

    public static final Entry<PuddleSlimeEntity> PUDDLE = register("puddle", -1, 0xFF38B8E6, PuddleSlimeEntity::new, b -> b
            .diet(Diet.of(Diet.WATER))
            .baseLocomotion(LocomotionType.SLIDE)
            .products(new SlimeType.Product(ModItems.PUDDLE_PLORT, 1))
            .customMoodAll().usedUnionCustom()
    );

}
