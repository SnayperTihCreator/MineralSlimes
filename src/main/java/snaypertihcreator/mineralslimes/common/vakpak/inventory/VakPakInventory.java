package snaypertihcreator.mineralslimes.common.vakpak.inventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.VakPakVacuumContext;

public final class VakPakInventory implements InventoryLikes.VakPakInventoryMutable{
    public static final int MIN_SLOTS = 4;

    public static final Codec<VakPakInventory> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            VakPakSlot.CODEC.listOf().fieldOf("slots").forGetter(i -> i.slots),
            Codec.INT.lenientOptionalFieldOf("selected", 0).forGetter(i -> i.selected)
    ).apply(inst, VakPakInventory::new));

    private final List<VakPakSlot> slots;
    private int selected;

    public VakPakInventory(@Nullable List<VakPakSlot> slots, int selected) {
        this.slots = slots != null ? new ArrayList<>(slots) : new ArrayList<>();
        while (this.slots.size() < MIN_SLOTS) this.slots.add(VakPakSlotEmpty.INSTANCE);
        this.selected = Math.clamp(selected, 0, this.slots.size() - 1);
    }

    public VakPakInventory() {
        this(null, 0);
    }

    public VakPakInventory(@Nullable VakPakInventory other) {
        this(other == null ? null : deepCopySlots(other.slots), other == null ? 0 : other.selected);
    }

    private static @NotNull List<VakPakSlot> deepCopySlots(@NotNull List<VakPakSlot> src) {
        List<VakPakSlot> out = new ArrayList<>(src.size());
        for (VakPakSlot slot : src) out.add(slot.copy());
        return out;
    }

    public static InventoryLikes.VakPakSlotCapacity slotCapacity(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        Map<VakPakSlotType, Integer> capacities = new HashMap<>();
        capacities.put(VakPakSlotType.EMPTY, MIN_SLOTS);

        if (upgrades != null) {
            capacities.put(VakPakSlotType.EMPTY, MIN_SLOTS + upgrades.level(ModUpgradeTypes.SLOT_COUNT) * 2);

            if (upgrades.has(ModUpgradeTypes.LIQUID_SLOT))
                capacities.put(VakPakSlotType.WATER, upgrades.level(ModUpgradeTypes.LIQUID_SLOT));

            if (upgrades.has(ModUpgradeTypes.SAFE_VACUUMING))
                capacities.put(VakPakSlotType.SPIDER, upgrades.level(ModUpgradeTypes.SAFE_VACUUMING));
				    if (upgrades.level(ModUpgradeTypes.STRONG_VACUUMING)-1 > 0)
                capacities.put(VakPakSlotType.EVERYENTITY, upgrades.level(ModUpgradeTypes.STRONG_VACUUMING) - 1 + upgrades.level(ModUpgradeTypes.EVERY_VACUUMING));
        }

        return type -> capacities.getOrDefault(type, 0);
    }

    public boolean updateForUpgrades(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        InventoryLikes.VakPakSlotCapacity capacity = slotCapacity(upgrades);
        boolean changed = false;

        int regularSlots = (int) slots.stream().filter(slot -> !slot.getType().isDedicatedZone()).count();

        while (regularSlots < capacity.count(VakPakSlotType.EMPTY)) {
            slots.add(VakPakSlotEmpty.INSTANCE);
            regularSlots++;
            changed = true;
        }

        for (VakPakSlotType type : VakPakSlotType.allTypes()) {
            if (!type.isDedicatedZone()) continue;

            int count = (int) slots.stream().filter(slot -> slot.getType() == type).count();

            while (count < capacity.count(type)) {
                slots.add(type.createEmptySlot());
                count++;
                changed = true;
            }
        }

        return changed;
    }

    public boolean canVacuumEntity(Entity entity, @Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
				if (entity instanceof Slime entitySlime && entitySlime.getSize() > 2 && !upgrades.has(ModUpgradeTypes.STRONG_VACUUMING)) return false;
				if (!upgrades.has(ModUpgradeTypes.STRONG_VACUUMING) && entity instanceof Spider) return false;
        for (VakPakSlot slot : slots) {
            if (!slot.isEmpty() && slot.canStackEntity(entity, upgrades)) return true;
        }
        for (VakPakSlotType t : VakPakSlotType.allTypes()) {
            if (!t.asEntity().canCreate(entity, upgrades)) continue;
            if (!t.canCreateWith(upgrades)) continue;
            if (hasReceiverFor(t)) return true;
        }
				if (entity instanceof Spider && upgrades.has(ModUpgradeTypes.STRONG_VACUUMING) && !upgrades.has(ModUpgradeTypes.SAFE_VACUUMING)) return true;
        return false;
    }

    public boolean tryVacuumEntity(Entity entity, @Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        int cap = VakPakSlotEntity.capacity(upgrades);
				int scap = VakPakSlotSpider.capacity(upgrades);
        VakPakUtil.EntitySplitter.Split split = null;

        for (VakPakSlot slot : slots) {
            if (slot.isEmpty()) continue;
            if (slot instanceof VakPakSlotEntity es) {
                if (!es.mayAccept(entity, upgrades)) continue;
                if (split == null) split = VakPakUtil.EntitySplitter.split(entity);
                if (es.insertSplit(split, cap)) {
                    entity.discard();
                    return true;
                }
            } else if (slot instanceof VakPakSlotSpider ss) {
                if (!ss.mayAccept(entity, upgrades)) continue;
                if (split == null) split = VakPakUtil.EntitySplitter.split(entity);
                if (ss.insertSplit(split, scap)) {
                    entity.discard();
                    return true;
                }
            } else if (slot.canStackEntity(entity, upgrades) && slot.vacuumEntity(entity, upgrades)) return true;
        }

        VakPakSlot newSlot = createSlotFor(entity, upgrades);
        return newSlot != null && putIntoReplaceable(newSlot);
    }

    @SuppressWarnings("unused")
    public boolean canVacuumBlock(VakPakVacuumContext ctx, @Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        for (VakPakSlot slot : slots)
            if (!slot.isEmpty() && slot.canStackBlock(ctx)) return true;
        for (VakPakSlotType type : VakPakSlotType.allTypes()) {
            if (!type.asBlock().canCreate(ctx.getState(), upgrades)) continue;
            if (!type.canCreateWith(upgrades)) continue;
            if (hasReceiverFor(type)) return true;
        }
        return false;
    }

    public boolean tryVacuumBlock(VakPakVacuumContext ctx, @Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        for (VakPakSlot slot : slots) {
            if (slot.isEmpty()) continue;
            if (slot.canStackBlock(ctx) && slot.vacuumBlock(ctx)) return true;
        }

        VakPakSlot newSlot = createSlotFor(ctx, upgrades);
        return newSlot != null && putIntoReplaceable(newSlot);
    }

    @Nullable
    private VakPakSlot createSlotFor(Entity entity, @Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        for (VakPakSlotType type : VakPakSlotType.allTypes()) {
            if (!type.asEntity().canCreate(entity, upgrades)) continue;
            if (!type.canCreateWith(upgrades)) continue;
            if (!hasReceiverFor(type)) continue;
            VakPakSlot slot = type.asEntity().create(entity, upgrades);
            if (slot != null) return slot;
        }
        return null;
    }

    @Nullable
    private VakPakSlot createSlotFor(VakPakVacuumContext ctx, @Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        for (VakPakSlotType type : VakPakSlotType.allTypes()) {
            if (!type.asBlock().canCreate(ctx.getState(), upgrades)) continue;
            if (!type.canCreateWith(upgrades)) continue;
            if (!hasReceiverFor(type)) continue;
            VakPakSlot slot = type.asBlock().create(ctx);
            if (slot != null) return slot;
        }
        return null;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean hasReceiverFor(VakPakSlotType newType) {
        for (VakPakSlot slot : slots)
            if (slot.canAcceptNewSlot(newType)) return true;
        return false;
    }

    private boolean putIntoReplaceable(VakPakSlot newSlot) {
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).canAcceptNewSlot(newSlot.getType())) {
                slots.set(i, newSlot);
                return true;
            }
        }
        return false;
    }

    @Contract(pure = true)
    @SuppressWarnings("unused")
    public @NotNull @Unmodifiable List<VakPakSlot> slots() { return List.copyOf(slots); }
    public int selectedIndex() { return selected; }

    public void clearSelected() {
        VakPakSlot current = slots.get(selected);
        if (!current.canBeReplaced()) return;
        slots.set(selected, current.getType().isDedicatedZone()
                ? current.getType().createEmptySlot() : VakPakSlotEmpty.INSTANCE);
    }

    public void selectNext() { selected = (selected + 1) % slots.size(); }
    public void selectPrev() { selected = Math.floorMod(selected - 1, slots.size()); }
    public VakPakSlot peekSelected() { return slots.get(selected); }

    public VakPakSlot getSlot(int index) { return slots.get(index); }
    public int size() { return slots.size(); }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof VakPakInventory other)) return false;
        return this.selected == other.selected && this.slots.equals(other.slots);
    }

    @Override
    public int hashCode() {
        return Objects.hash(slots, selected);
    }
}
