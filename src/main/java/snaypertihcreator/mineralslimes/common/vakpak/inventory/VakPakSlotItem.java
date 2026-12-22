package snaypertihcreator.mineralslimes.common.vakpak.inventory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.EntityVacuumContext;

import java.util.Objects;
import java.util.Optional;

public final class VakPakSlotItem extends VakPakSlot {
    private final ItemStack prototype;
    private int amount;

    public static final MapCodec<VakPakSlotItem> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            ItemStack.OPTIONAL_CODEC.fieldOf("data").forGetter(VakPakSlotItem::getStack),
            Codec.INT.lenientOptionalFieldOf("amount").forGetter(s -> Optional.of(s.amount))
    ).apply(inst, (stack, amount) -> new VakPakSlotItem(stack, amount.orElseGet(stack::getCount))));

    public static final VakPakSlotType.EntitySlotFactory FACTORY = new VakPakSlotType.EntitySlotFactory (){
        @Override
        public boolean canCreate(@NotNull EntityVacuumContext ctx) {
            return ctx.isNotEmptyItemEntity();
        }

        @Override
        public @NotNull VakPakSlot create(@NotNull EntityVacuumContext ctx) {
            ItemEntity ie = (ItemEntity) ctx.getEntity();
            ItemStack incoming = ie.getItem();
            int take = Math.max(0, Math.min(incoming.getCount(), capacity(ctx.upgrades())));
            VakPakSlotItem slot = new VakPakSlotItem(incoming.copy(), take);
            incoming.shrink(take);
            if (incoming.isEmpty()) ie.discard();
            else ie.setItem(incoming);
            return slot;
        }
    };

    public VakPakSlotItem(@NotNull ItemStack stack, int amount) {
        this.prototype = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        this.amount = this.prototype.isEmpty() ? 0 : Math.max(0, amount);
    }

    public VakPakSlotItem() {
        this(ItemStack.EMPTY, 0);
    }

    public @NotNull ItemStack getStack() { return prototype.copy(); }
    public int amount() { return amount; }

    @Override public VakPakSlotType getType() { return VakPakSlotType.ITEM; }
    @Override public boolean isEmpty() { return amount <= 0; }
    @Override public VakPakSlot copy() { return new VakPakSlotItem(prototype, amount); }
    @Override public boolean canBeReplaced() { return isEmpty(); }

    @Override
    public Component displayName() {
        return amount > 1 ? prototype.getHoverName().copy().append(" ×" + amount) : prototype.getHoverName();
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof VakPakSlotItem other && this.amount == other.amount && ItemStack.matches(this.prototype, other.prototype);
    }
    @Override
    public int hashCode() { return Objects.hash(this.prototype, this.amount); }


    @Override
    public boolean shoot(Level level, Player player, Vec3 spawnPos, Vec3 shootVec) {
        if (amount <= 0) return false;
        ItemEntity itemEntity = new ItemEntity(level, spawnPos.x, spawnPos.y, spawnPos.z, prototype.copy());
        itemEntity.setDeltaMovement(shootVec);
        itemEntity.setPickUpDelay(20);
        if (!level.addFreshEntity(itemEntity)) return false;
        amount--;
        return true;
    }

    @Override
    public boolean canStackEntity(@NotNull EntityVacuumContext ctx) {
        if (!ctx.isNotEmptyItemEntity()) return false;
        return ItemStack.isSameItemSameComponents(prototype, ((ItemEntity)ctx.getEntity()).getItem())
                && amount < capacity(ctx.upgrades());
    }

    @Override
    public boolean vacuumEntity(@NotNull EntityVacuumContext ctx) {
        if (!ctx.isItemEntity()) return false;

        var ie = (ItemEntity) ctx.getEntity();
        if (tryStack(ie.getItem(), capacity(ctx.upgrades())) <= 0) return false;

        if (ie.getItem().isEmpty()) ie.discard();
        return true;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean canAccept(ItemStack incoming, int capacity) {
        return !isEmpty() && ItemStack.isSameItemSameComponents(this.prototype, incoming) && this.amount < capacity;
    }

    public int tryStack(ItemStack incoming, int capacity) {
        if (!canAccept(incoming, capacity)) return 0;

        int toTransfer = Math.min(capacity - this.amount, incoming.getCount());
        this.amount += toTransfer;
        incoming.shrink(toTransfer);

        return toTransfer;
    }

    public static int capacity(@Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        return VakPakUtil.getCapacity(upgrades);
    }
}