package snaypertihcreator.mineralslimes.common.vakpak.inventory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import snaypertihcreator.mineralslimes.common.ModTags;
import snaypertihcreator.mineralslimes.common.effect.ModEffects;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class VakPakSlotEveryEntity extends VakPakSlot {
    public static final int MAX_GROUPS = 8;
    public static final Component UNKNOWN_ENTITY = Component.translatable("mineralslimes.vakpak.unknown_entity");

    public static final MapCodec<VakPakSlotEveryEntity> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            VakPakUtil.EntityGroup.CODEC.listOf().optionalFieldOf("groups", List.of()).forGetter(VakPakSlotEveryEntity::groups),
            CompoundTag.CODEC.optionalFieldOf("data").forGetter(VakPakSlotEveryEntity::legacyData),
            Codec.INT.optionalFieldOf("count").forGetter(VakPakSlotEveryEntity::legacyCount)
    ).apply(inst, (groups, data, count) ->
            fromCodec(groups, data.orElse(null), count.orElse(null))
    ));

    public static final VakPakSlotType.EntitySlotFactory FACTORY = new VakPakSlotType.EntitySlotFactory() {
        @Override
        public boolean canCreate(Entity entity, UpgradesLikes.VakPakUpgradesView upgrades) {
            return !(entity instanceof Spider || entity instanceof Slime || entity.getType().is(ModTags.Entities.VAKED));
        }

        @Override
        public @NotNull VakPakSlot create(Entity entity, UpgradesLikes.VakPakUpgradesView upgrades) {
            VakPakSlotEveryEntity slot = new VakPakSlotEveryEntity();
            slot.insertSplit(VakPakUtil.EntitySplitter.split(entity), capacity(upgrades));
            entity.discard();
            return slot;
        }
    };

    private final List<VakPakUtil.EntityGroup> groups;
    private ResourceLocation typeId;

    public VakPakSlotEveryEntity(List<VakPakUtil.EntityGroup> groups) {
        this.groups = new ArrayList<>(groups);
        this.groups.removeIf(VakPakUtil.EntityGroup::isEmpty);
        syncType();
    }

    public VakPakSlotEveryEntity() {
        this(List.of());
    }

    @Deprecated(forRemoval = true)
    @Contract("_, _, _ -> new")
    private static @NotNull VakPakSlotEveryEntity fromCodec(@NotNull List<VakPakUtil.EntityGroup> groups, @Nullable CompoundTag legacyData, @Nullable Integer legacyCount) {
        int n = legacyCount != null ? legacyCount : 0;
        if (groups.isEmpty() && legacyData != null && n > 0) {
            VakPakUtil.EntitySplitter.Split s = VakPakUtil.EntitySplitter.fromSaved(legacyData);
            VakPakUtil.EntityGroup.Run run = new VakPakUtil.EntityGroup.Run(s.unique(), Math.min(n, 64));
            return new VakPakSlotEveryEntity(List.of(new VakPakUtil.EntityGroup(s.template(), List.of(run))));
        }
        return new VakPakSlotEveryEntity(groups);
    }

    @Deprecated(forRemoval = true)
    @Contract(pure = true)
    private @NotNull Optional<CompoundTag> legacyData() { return Optional.empty(); }
    @Deprecated(forRemoval = true)
    @Contract(pure = true)
    private @NotNull Optional<Integer> legacyCount() { return Optional.empty(); }

    @Nullable
    public EntityType<?> entityType() {
        if (typeId == null) return null;
        return BuiltInRegistries.ENTITY_TYPE.getOptional(typeId).orElse(null);
    }

    @Override
    public Component displayName() {
        EntityType<?> type = entityType();
        return type != null ? type.getDescription() : UNKNOWN_ENTITY;
    }

    public static int capacity(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
				return VakPakUtil.getCapacity(upgrades);
    }


    public boolean mayAccept(@NotNull Entity entity, UpgradesLikes.VakPakUpgradesView upgrades) {
        if (!getType().asEntity().canCreate(entity, upgrades)) return false;
        if (count() >= capacity(upgrades)) return false;
        if (!groups.isEmpty() && typeId == null) return false;
        return typeId == null || typeId.equals(EntityType.getKey(entity.getType()));
    }

    public boolean insertSplit(VakPakUtil.EntitySplitter.Split s, int capacity) {
        if (count() >= capacity) return false;
        if (typeId != null && !typeId.equals(s.typeId())) return false;

        for (VakPakUtil.EntityGroup g : groups) {
            if (g.matches(s)) {
                g.push(s.unique());
                return true;
            }
        }
        if (groups.size() >= MAX_GROUPS) return false;

        VakPakUtil.EntityGroup created = new VakPakUtil.EntityGroup(s.template(), List.of());
        created.push(s.unique());
        groups.add(created);
        syncType();
        return true;
    }

    @Override
    public boolean canStackEntity(Entity entity, UpgradesLikes.VakPakUpgradesView upgrades) {
        return getType().asEntity().canCreate(entity, upgrades) && mayAccept(entity, upgrades);
    }

    @Override
    public boolean vacuumEntity(Entity entity, UpgradesLikes.VakPakUpgradesView upgrades) {
        if (!canStackEntity(entity, upgrades)) return false;
        if (!insertSplit(VakPakUtil.EntitySplitter.split(entity), capacity(upgrades))) return false;
        entity.discard();
        return true;
    }

    @Override
    public boolean shoot(Level level, Player player, Vec3 spawnPos, Vec3 shootVec) {
    if (groups.isEmpty()) return false;

    int idx = groups.size() - 1;
    VakPakUtil.EntityGroup group = groups.get(idx);
    if (group.isEmpty()) {
        groups.remove(idx);
        syncType();
        return false;
    }

    CompoundTag full = VakPakUtil.EntitySplitter.merge(group.template(), group.peekUnique());
    Entity spawned = EntityType.loadEntityRecursive(full, level, e -> {
        e.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), player.getXRot());
        e.setDeltaMovement(shootVec);
        e.resetFallDistance();
        e.hasImpulse = true;
        e.hurtMarked = true;
        return e;
    });
    if (spawned == null || !level.addFreshEntity(spawned)) return false;
		if (spawned instanceof LivingEntity target) {
				target.addEffect(new MobEffectInstance(ModEffects.DIZZY, 60, 0, false, false, false));
    }

    group.pop();
    if (group.isEmpty()) {
        groups.remove(idx);
        syncType();
    }
    return true;
}
    @Override
    public boolean canAcceptNewSlot(VakPakSlotType newType) {
				return isEmpty() && newType == getType();
    }


    @Override public VakPakSlotType getType() { return VakPakSlotType.EVERYENTITY; }
    @Override public boolean isEmpty() { return groups.isEmpty(); }
    @Override public boolean canBeReplaced() { return isEmpty(); }

    @Override
    public VakPakSlot copy() {
        return new VakPakSlotEveryEntity(groups.stream().map(VakPakUtil.EntityGroup::copy).toList());
    }

    public List<VakPakUtil.EntityGroup> groups() { return List.copyOf(groups); }

    public int count() {
        int sum = 0;
        for (VakPakUtil.EntityGroup g : groups) sum += g.total();
        return sum;
    }

    private void syncType() {
        typeId = groups.isEmpty() ? null : ResourceLocation.tryParse(groups.getFirst().template().getString("id"));
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof VakPakSlotEveryEntity other && groups.equals(other.groups);
    }

    @Override
    public int hashCode() {
        return groups.hashCode();
    }
}
