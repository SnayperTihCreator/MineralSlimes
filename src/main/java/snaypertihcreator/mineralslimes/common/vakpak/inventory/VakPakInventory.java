package snaypertihcreator.mineralslimes.common.vakpak.inventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;


import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.BlockVacuumContext;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.EntityVacuumContext;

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

    public boolean updateForUpgrades(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        boolean changed = false;

        int regularSlots = (int) slots.stream().filter(slot -> !slot.getType().isDedicatedZone()).count();

        int regularCapacity = VakPakSlotType.EMPTY.capacity(upgrades);

        while (regularSlots < regularCapacity) {
            slots.add(VakPakSlotEmpty.INSTANCE);
            regularSlots++;
            changed = true;
        }

        for (VakPakSlotType type : VakPakSlotType.allTypes()) {
            if (!type.isDedicatedZone()) continue;

            int count = (int) slots.stream().filter(slot -> slot.getType() == type).count();

            int capacity = type.capacity(upgrades);

            while (count < capacity) {
                slots.add(type.createEmptySlot());
                count++;
                changed = true;
            }
        }

        return changed;
    }

    public boolean canVacuumEntity(EntityVacuumContext ctx) {
				if (ctx.getEntity() instanceof Slime entitySlime && entitySlime.getSize() > 2 && !ctx.upgrades().has(ModUpgradeTypes.STRONG_VACUUMING)) return false;
				if (!ctx.upgrades().has(ModUpgradeTypes.STRONG_VACUUMING) && ctx.getEntity() instanceof Spider) return false;
        for (VakPakSlot slot : slots) {
            if (slot.isEmpty()) continue;

            if (slot instanceof VakPakSlotEntity es) {
                if (es.mayAccept(ctx)) return true;
            } else if (slot.canStackEntity(ctx)) return true;
        }

        for (VakPakSlotType type : VakPakSlotType.allTypes()) {
            if (!type.asEntity().canCreate(ctx)) continue;
            if (!type.canCreateWith(ctx.upgrades())) continue;
            if (hasReceiverFor(type)) return true;
        }

				if (ctx.getEntity() instanceof Spider && ctx.upgrades().has(ModUpgradeTypes.STRONG_VACUUMING) && !ctx.upgrades().has(ModUpgradeTypes.SAFE_VACUUMING)) return true;
        return false;
    }

    public boolean tryVacuumEntity(@NotNull EntityVacuumContext ctx) {
        int cap = VakPakSlotEntity.capacity(ctx.upgrades());
				int scap = VakPakSlotSpider.capacity(ctx.upgrades());
        VakPakUtil.EntitySplitter.Split split = null;

        for (VakPakSlot slot : slots) {
            if (slot.isEmpty()) continue;
            if (slot instanceof VakPakSlotEntity es) {
                if (!es.mayAccept(ctx)) continue;
                if (split == null) split = VakPakUtil.EntitySplitter.split(ctx.getEntity());
                if (es.insertSplit(split, cap)) {
                    ctx.getEntity().discard();
                    return true;
                }
            } else if (slot instanceof VakPakSlotSpider ss) {
                if (!ss.mayAccept(ctx)) continue;
                if (split == null) split = VakPakUtil.EntitySplitter.split(ctx.getEntity());
                if (ss.insertSplit(split, scap)) {
                    ctx.getEntity().discard();
                    return true;
                }
            } else if (slot.canStackEntity(ctx) && slot.vacuumEntity(ctx)) return true;
        }

        VakPakSlot newSlot = createSlotFor(ctx);
        return newSlot != null && putIntoReplaceable(newSlot);
    }

    @SuppressWarnings("unused")
    public boolean canVacuumBlock(BlockVacuumContext ctx) {
        for (VakPakSlot slot : slots)
            if (!slot.isEmpty() && slot.canStackBlock(ctx)) return true;
        for (VakPakSlotType type : VakPakSlotType.allTypes()) {
            if (!type.asBlock().canCreate(ctx.getState(), ctx.upgrades())) continue;
            if (!type.canCreateWith(ctx.upgrades())) continue;
            if (hasReceiverFor(type)) return true;
        }
        return false;
    }

    public boolean tryVacuumBlock(BlockVacuumContext ctx) {
        for (VakPakSlot slot : slots) {
            if (slot.isEmpty()) continue;
            if (slot.canStackBlock(ctx) && slot.vacuumBlock(ctx)) return true;
        }

        VakPakSlot newSlot = createSlotFor(ctx);
        return newSlot != null && putIntoReplaceable(newSlot);
    }

    @Nullable
    private VakPakSlot createSlotFor(EntityVacuumContext ctx) {
        for (VakPakSlotType type : VakPakSlotType.allTypes()) {
            if (!type.asEntity().canCreate(ctx)) continue;
            if (!type.canCreateWith(ctx.upgrades())) continue;
            if (!hasReceiverFor(type)) continue;
            VakPakSlot slot = type.asEntity().create(ctx);
            if (slot != null) return slot;
        }
        return null;
    }

    @Nullable
    private VakPakSlot createSlotFor(BlockVacuumContext ctx) {
        for (VakPakSlotType type : VakPakSlotType.allTypes()) {
            if (!type.asBlock().canCreate(ctx.getState(), ctx.upgrades())) continue;
            if (!type.canCreateWith(ctx.upgrades())) continue;
            if (!hasReceiverFor(type)) continue;
            VakPakSlot slot = type.asBlock().create(ctx);
            if (slot != null) return slot;
        }
        return null;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean hasReceiverFor(VakPakSlotType newType) {
        for (VakPakSlot slot : slots) if (slot.canAcceptNewSlot(newType)) return true;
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
