package snaypertihcreator.mineralslimes.common.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.items.VakPakItem;
import snaypertihcreator.mineralslimes.common.vakpak.VakPakController;


@EventBusSubscriber(modid = MineralSlimes.MODID)
public class ModNetworking {

    @SubscribeEvent
    public static void onRegisterPayloads(@NotNull RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(VakPakPayload.Shoot.TYPE, VakPakPayload.Shoot.STREAM_CODEC, ModNetworking::handleShoot);
        registrar.playToServer(VakPakPayload.Select.TYPE, VakPakPayload.Select.STREAM_CODEC, ModNetworking::handleSelect);
        registrar.playToServer(VakPakPayload.Vacuum.TYPE, VakPakPayload.Vacuum.STREAM_CODEC, ModNetworking::handleVacuum);
    }

    private static void handleShoot(VakPakPayload.Shoot payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.getMainHandItem().getItem() instanceof VakPakItem)
                VakPakItem.shoot(player, player.getMainHandItem());
        });
    }

    private static void handleSelect(VakPakPayload.Select payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof VakPakItem)) return;

            var inv = VakPakItem.refreshInventory(stack);
            if (payload.delta() > 0) inv.selectNext();
            else inv.selectPrev();

            VakPakItem.INVENTORY.set(stack, inv);
            VakPakItem.STATE.set(stack, VakPakItem.VakPakState.SLOT_CHANGE);
            VakPakItem.STATE_TICK.set(stack, player.level().getGameTime());
        });
    }

    private static void handleVacuum(VakPakPayload.Vacuum payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!(player.getMainHandItem().getItem() instanceof VakPakItem)) return;

            if (payload.start()) VakPakController.start(player);
            else VakPakController.stop(player);
        });
    }
}
