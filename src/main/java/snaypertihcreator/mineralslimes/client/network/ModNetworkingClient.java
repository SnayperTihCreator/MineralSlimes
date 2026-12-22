package snaypertihcreator.mineralslimes.client.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.items.VakPakItem;
import snaypertihcreator.mineralslimes.common.network.VakPakPayload;

@EventBusSubscriber(modid = MineralSlimes.MODID, value = Dist.CLIENT)
public class ModNetworkingClient {
    private static boolean vacuumActive = false;
    private static int shootCooldown = 0;

    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;
        if (!(player.getMainHandItem().getItem() instanceof VakPakItem)) return;

        if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT)
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseKey(InputEvent.@NotNull InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;
        if (!(player.getMainHandItem().getItem() instanceof VakPakItem)) return;

        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) { stopVacuum(); return; }

        boolean holdingVakPak = mc.screen == null && mc.isWindowActive()
                && player.getMainHandItem().getItem() instanceof VakPakItem;

        if (!holdingVakPak) { stopVacuum(); return; }

        long window = mc.getWindow().getWindow();
        boolean lmb = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean rmb = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

        ItemStack stack = player.getMainHandItem();
        if (shootCooldown > 0) shootCooldown--;
        if (lmb && shootCooldown <= 0) {
            shootCooldown = 5;
            PacketDistributor.sendToServer(VakPakPayload.Shoot.INSTANCE);
            VakPakItem.STATE.set(stack, VakPakItem.VakPakState.SHOT);
            VakPakItem.STATE_TICK.set(stack, player.level().getGameTime());
        }

        if (rmb && !vacuumActive) {
            vacuumActive = true;
            PacketDistributor.sendToServer(new VakPakPayload.Vacuum(true));
            VakPakItem.STATE.set(stack, VakPakItem.VakPakState.USED);
            VakPakItem.STATE_TICK.set(stack, player.level().getGameTime());
        } else if (!rmb && vacuumActive) {
            stopVacuum();
        }
    }

    private static void stopVacuum() {
        if (vacuumActive) {
            vacuumActive = false;
            PacketDistributor.sendToServer(new VakPakPayload.Vacuum(false));
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.getMainHandItem().getItem() instanceof VakPakItem)
                VakPakItem.STATE.set(mc.player.getMainHandItem(), VakPakItem.VakPakState.NORMAL);
        }
    }
}