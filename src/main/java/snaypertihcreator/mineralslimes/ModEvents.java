package snaypertihcreator.mineralslimes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import snaypertihcreator.mineralslimes.common.ModTags;
import snaypertihcreator.mineralslimes.common.advancement.ModAdvancement;
import snaypertihcreator.mineralslimes.common.blocks.PartHolderBlock;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import snaypertihcreator.mineralslimes.common.items.VakPakItem;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;

@EventBusSubscriber(modid = MineralSlimes.MODID)
public class ModEvents {
    @SubscribeEvent
    public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        for (var slime: ModSlimes.all())
            event.put(slime.entityType(), AbstractSlimeEntity.createAttributes(slime.slimeType()).build());
    }

    @SuppressWarnings("resource")
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        long now = event.getServer().overworld().getGameTime();

        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof VakPakItem)) continue;

            VakPakItem.VakPakState state = VakPakItem.STATE.get(stack);
            if (state == null || state == VakPakItem.VakPakState.NORMAL || state == VakPakItem.VakPakState.USED) continue;

            Long startedAt = VakPakItem.STATE_TICK.get(stack);
            if (startedAt == null) {
                VakPakItem.STATE.set(stack, VakPakItem.VakPakState.NORMAL);
                continue;
            }

            long elapsed = now - startedAt;
            if (elapsed >= state.durationTicks()) {
                VakPakItem.STATE.set(stack, VakPakItem.VakPakState.NORMAL);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (!(state.getBlock() instanceof PartHolderBlock)) return;
        if (!event.getItemStack().is(ModTags.Items.WRENCH)) return;
        event.setUseBlock(TriState.TRUE);
    }


@SubscribeEvent
public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    ItemStack crafted = event.getCrafting();
    if (!(crafted.getItem() instanceof VakPakItem)) return;
    if (!VakPakItem.UPGRADES.getOrDefault(crafted).has(ModUpgradeTypes.SAFE_VACUUMING)) return;

    ModAdvancement.awardAdvancement(player, MineralSlimes.modLoc("safe_upgrade"));
}


}
