package snaypertihcreator.mineralslimes.common.advancement;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public final class ModAdvancement {

    public static void awardAdvancement(@NotNull Player player, ResourceLocation id) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        AdvancementHolder holder = serverPlayer.server.getAdvancements().get(id);
        if (holder == null) return;

        var progress = serverPlayer.getAdvancements().getOrStartProgress(holder);
        if (progress.isDone()) return;

        for (String criterion : progress.getRemainingCriteria())
            serverPlayer.getAdvancements().award(holder, criterion);
    }
}
