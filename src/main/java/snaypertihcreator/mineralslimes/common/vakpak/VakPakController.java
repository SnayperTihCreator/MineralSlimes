package snaypertihcreator.mineralslimes.common.vakpak;


import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.items.VakPakItem;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = MineralSlimes.MODID)
public final class VakPakController {
    private static final Set<UUID> VACUUMING = new HashSet<>();

    private VakPakController() {}

    public static void start(@NotNull ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof VakPakItem)) return;

        if (!VACUUMING.add(player.getUUID())) return;

        VakPakItem.STATE.set(stack, VakPakItem.VakPakState.USED);
        VakPakItem.STATE_TICK.set(stack, player.level().getGameTime());
    }

    public static void stop(@NotNull ServerPlayer player) {
        VACUUMING.remove(player.getUUID());

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof VakPakItem)) return;

        VakPakItem.STATE.set(stack, VakPakItem.VakPakState.NORMAL);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.@NotNull Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!VACUUMING.contains(player.getUUID())) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof VakPakItem)) {
            VACUUMING.remove(player.getUUID());
            return;
        }

        VakPakItem.vacuumTick(player, stack);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.@NotNull PlayerLoggedOutEvent event) {
        VACUUMING.remove(event.getEntity().getUUID());
    }
}

