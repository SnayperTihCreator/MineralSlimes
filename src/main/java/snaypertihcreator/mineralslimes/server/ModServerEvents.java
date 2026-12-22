package snaypertihcreator.mineralslimes.server;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.server.command.SpawnLargoCommand;

@EventBusSubscriber(modid = MineralSlimes.MODID)
public class ModServerEvents {
    @SubscribeEvent
    public static void onRegisterCommands(@NotNull RegisterCommandsEvent event) {
        SpawnLargoCommand.register(event.getDispatcher());
    }
}
