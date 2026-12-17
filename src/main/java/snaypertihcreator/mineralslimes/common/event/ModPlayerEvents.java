
package snaypertihcreator.mineralslimes.common.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.items.VakPakItem;

@EventBusSubscriber(modid = MineralSlimes.MODID)
public class ModPlayerEvents {
    @SuppressWarnings("resource")
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.@NotNull Post event) {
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
            if (elapsed >= state.durationTicks())
                VakPakItem.STATE.set(stack, VakPakItem.VakPakState.NORMAL);
        }
    }
}
