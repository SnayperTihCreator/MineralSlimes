package snaypertihcreator.mineralslimes.common.vakpak.inventory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.items.VakPakItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class VakPakUtil {
    private VakPakUtil() {}

    public static final int BASE_CAPACITY = 16;

    public static int getCapacity(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        if (upgrades == null) return BASE_CAPACITY;
        var level = upgrades.level(ModUpgradeTypes.SLOT_STACK);
        if (level % 2 == 0) return BASE_CAPACITY * (1 << (level / 2));
        else return (BASE_CAPACITY * 3 / 2) * (1 << ((level - 1) / 2));
    }

    public static final class EntitySplitter {
        private static final Set<String> UNIQUE = Set.of(
                "CustomName", "CustomNameVisible", "Health", "Age", "InLove", "Owner", "Sitting",
                "Invulnerable", "Team", "Passengers",
                "Inventory", "Items", "ArmorItems", "HandItems", "ArmorDropChances", "HandDropChances",
                "Xp", "Offers", "Gossips", "Size", "active_effects"
        );

        private static final Set<String> TRANSIENT = Set.of(
                "UUID", "Pos", "Motion", "Rotation", "OnGround", "FallDistance", "FallFlying",
                "PortalCooldown", "Fire", "Air", "HurtTime", "HurtByTimestamp", "DeathTime",
                "leash", "Leash", "Brain", "attributes", "NeoForgeData", "neoforge:spawn_type"
        );

        public record Split(ResourceLocation typeId, CompoundTag template, CompoundTag unique, int templateHash) {
            public Split {
                template = template.copy();
                unique = unique.copy();
            }

            @Override
            public @NotNull CompoundTag template() { return template.copy(); }
            @Override
            public @NotNull CompoundTag unique() { return unique.copy(); }
        }

        public static @NotNull Split split(@NotNull Entity entity){
				    VakPakItem.removeBypassTag(entity);

            CompoundTag full = new CompoundTag();
            entity.saveWithoutId(full);
            full.putString("id", EntityType.getKey(entity.getType()).toString());
            strip(full);

            if (entity instanceof LivingEntity living && living.getHealth() >= living.getMaxHealth())
                full.remove("Health");
            return partition(full);
        }

        public static @NotNull Split fromSaved(@NotNull CompoundTag saved) {
            CompoundTag full = saved.copy();
            strip(full);
            return partition(full);
        }

        public static @NotNull CompoundTag merge(@NotNull CompoundTag template, CompoundTag unique) {
            CompoundTag full = template.copy();
            full.merge(unique);
            return full;
        }

        @Contract("_ -> new")
        private static @NotNull Split partition(@NotNull CompoundTag full) {
            CompoundTag template = new CompoundTag();
            CompoundTag unique = new CompoundTag();
            for (String key : full.getAllKeys()) {
                Tag value = full.get(key);
                if (value == null) continue;
                (UNIQUE.contains(key) ? unique : template).put(key, value);
            }
            String id = template.getString("id");
            ResourceLocation typeId = ResourceLocation.tryParse(id);
            if (typeId == null)
                throw new IllegalArgumentException("Invalid entity type id: " + id);
            return new Split(typeId, template, unique, template.hashCode());
        }

        private static void strip(CompoundTag tag) {
            for (String key : TRANSIENT) tag.remove(key);
            if (tag.contains("Passengers", Tag.TAG_LIST)) {
                for (Tag passenger : tag.getList("Passengers", Tag.TAG_COMPOUND)) strip((CompoundTag) passenger);
            }
        }
    }

    public static final class EntityGroup {
        public record Run(CompoundTag data, int count) {
            public static final Codec<Run> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                    CompoundTag.CODEC.fieldOf("data").forGetter(Run::data),
                    Codec.intRange(1, Integer.MAX_VALUE).fieldOf("count").forGetter(Run::count)
            ).apply(inst, Run::new));

            public Run {
                data = data.copy();
                if (count < 1) throw new IllegalArgumentException("Invalid run count: " + count);
            }

            @Override
            public @NotNull CompoundTag data() {
                return data.copy();
            }
        }

        public static final Codec<EntityGroup> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                CompoundTag.CODEC.fieldOf("template").forGetter(EntityGroup::template),
                Run.CODEC.listOf().fieldOf("stack").forGetter(EntityGroup::runs)
        ).apply(inst, EntityGroup::new));

        private final CompoundTag template;
        private final int templateHash;
        private final ArrayList<Run> stack;
        private int total;

        public EntityGroup(@NotNull CompoundTag template, @NotNull List<Run> runs) {
            this.template = template.copy();
            this.templateHash = this.template.hashCode();
            this.stack = new ArrayList<>(runs.size());

            int sum = 0;
            for (Run run : runs) {
                this.stack.add(new Run(run.data(), run.count()));
                sum = Math.addExact(sum, run.count());
            }

            this.total = sum;
        }

        public boolean matches(EntitySplitter.@NotNull Split s) {
            return templateHash == s.templateHash() && template.equals(s.template());
        }

        public void push(CompoundTag unique) {
            int last = stack.size() - 1;

            if (last >= 0) {
                Run run = stack.get(last);

                if (run.data().equals(unique) && run.count() < Integer.MAX_VALUE) {
                    stack.set(last, new Run(run.data(), run.count() + 1));
                    total = Math.incrementExact(total);
                    return;
                }
            }

            stack.add(new Run(unique, 1));
            total = Math.incrementExact(total);
        }

        public @NotNull CompoundTag peekUnique() {
            if (stack.isEmpty()) throw new IllegalStateException("EntityGroup is empty");
            return stack.getLast().data();
        }

        public void pop() {
            if (stack.isEmpty()) throw new IllegalStateException("EntityGroup is empty");

            int last = stack.size() - 1;
            Run run = stack.get(last);

            if (run.count() <= 1) stack.remove(last);
            else stack.set(last, new Run(run.data(), run.count() - 1));

            total--;
        }


        public @NotNull CompoundTag template() { return template.copy(); }
        @Contract(pure = true)
        public @NotNull @Unmodifiable List<Run> runs() { return List.copyOf(stack); }
        public int total() { return total; }
        @SuppressWarnings("BooleanMethodIsAlwaysInverted")
        public boolean isEmpty() { return stack.isEmpty(); }

        @Contract(" -> new")
        public @NotNull EntityGroup copy() {
            return new EntityGroup(template, stack);
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof EntityGroup g
                    && templateHash == g.templateHash
                    && template.equals(g.template)
                    && stack.equals(g.stack);
        }

        @Override
        public int hashCode() {
            return Objects.hash(template, stack);
        }
    }
}
