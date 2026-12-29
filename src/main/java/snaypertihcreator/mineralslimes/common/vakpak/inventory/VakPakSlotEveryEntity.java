package snaypertihcreator.mineralslimes.common.vakpak.inventory;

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
import org.jetbrains.annotations.Unmodifiable;

import snaypertihcreator.mineralslimes.common.ModTags;
import snaypertihcreator.mineralslimes.common.effects.ModEffects;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.EntityVacuumContext;

import java.util.ArrayList;
import java.util.List;

public final class VakPakSlotEveryEntity extends VakPakSlot {
    public static final int MAX_GROUPS = 8;
    public static final Component UNKNOWN_ENTITY = Component.translatable("mineralslimes.vakpak.unknown_entity");

    public static final MapCodec<VakPakSlotEveryEntity> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            VakPakUtil.EntityGroup.CODEC.listOf().fieldOf("groups").forGetter(VakPakSlotEveryEntity::groups)).apply(inst, VakPakSlotEveryEntity::new));

    public static final VakPakSlotType.EntitySlotFactory FACTORY = new VakPakSlotType.EntitySlotFactory() {
        @Override
        public boolean canCreate(@NotNull EntityVacuumContext ctx) {
            return (ctx.getEntity() instanceof LivingEntity) &&
                    (ctx.getPlayer().isShiftKeyDown() ||
                            !(ctx.getEntity() instanceof Spider || ctx.getEntity() instanceof Slime || ctx.getEntity().getType().is(ModTags.Entities.VAKED)));
        }

        @Override
        public @Nullable VakPakSlot create(@NotNull EntityVacuumContext ctx) {
            VakPakSlotEveryEntity slot = new VakPakSlotEveryEntity();
            if (!slot.insertSplit(VakPakUtil.EntitySplitter.split(ctx.getEntity()), capacity(ctx.upgrades()))) return null;
            ctx.getEntity().discard();
            return slot;
        }
    };

    private final List<VakPakUtil.EntityGroup> groups;
    private ResourceLocation typeId;

    public VakPakSlotEveryEntity() {
        this(List.of());
    }

    public VakPakSlotEveryEntity(List<VakPakUtil.EntityGroup> groups) {
        this.groups = new ArrayList<>(groups);
        this.groups.removeIf(VakPakUtil.EntityGroup::isEmpty);

        if (this.groups.size() > MAX_GROUPS)
            throw new IllegalArgumentException("Too many entity groups: " + this.groups.size());

        ResourceLocation expected = null;

        for (VakPakUtil.EntityGroup group : this.groups) {
            ResourceLocation id = ResourceLocation.tryParse(group.template().getString("id"));

            if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id))
                throw new IllegalArgumentException("Invalid entity type id: " + id);
            if (expected != null && !expected.equals(id))
                throw new IllegalArgumentException("Mixed entity types in VakPakSlotEntity");
            expected = id;
        }

        this.typeId = expected;
    }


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


    public boolean mayAccept(EntityVacuumContext ctx) {
        if (!getType().asEntity().canCreate(ctx)) return false;
        if (count() >= capacity(ctx.upgrades())) return false;
        if (!groups.isEmpty() && typeId == null) return false;
        return typeId == null || typeId.equals(EntityType.getKey(ctx.getEntity().getType()));
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean insertSplit(VakPakUtil.EntitySplitter.Split s, int capacity) {
        if (count() >= capacity) return false;
        if (s.typeId() == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(s.typeId())) return false;
        if (capacity <= 0 || count() >= capacity) return false;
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
    public boolean canStackEntity(EntityVacuumContext ctx) {
        return getType().asEntity().canCreate(ctx) && mayAccept(ctx);
    }

    @Override
    public boolean vacuumEntity(EntityVacuumContext ctx) {
        if (!canStackEntity(ctx)) return false;
        if (!insertSplit(VakPakUtil.EntitySplitter.split(ctx.getEntity()), capacity(ctx.upgrades()))) return false;
        ctx.getEntity().discard();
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
            target.addEffect(new MobEffectInstance(ModEffects.VACUUMING, 60, 0, false, false, false));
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


    @Override
    public VakPakSlotType getType() {
        return VakPakSlotType.EVERYENTITY;
    }

    @Override
    public boolean isEmpty() {
        return groups.isEmpty();
    }

    @Override
    public boolean canBeReplaced() {
        return isEmpty();
    }

    @Contract(" -> new")
    @Override
    public @NotNull VakPakSlot copy() {
        return new VakPakSlotEveryEntity(groups.stream().map(VakPakUtil.EntityGroup::copy).toList());
    }

    public @NotNull @Unmodifiable List<VakPakUtil.EntityGroup> groups() {
        return groups.stream().map(VakPakUtil.EntityGroup::copy).toList();
    }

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
