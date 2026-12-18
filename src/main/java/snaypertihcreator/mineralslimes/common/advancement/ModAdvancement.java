package snaypertihcreator.mineralslimes.common.advancement;

import net.minecraft.resources.ResourceLocation;
import snaypertihcreator.mineralslimes.MineralSlimes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.advancements.AdvancementHolder;

public final class ModAdvancement {
				private static final ResourceLocation UNSAFE_SPIDER_ADVANCEMENT = MineralSlimes.modLoc("unsafe_spider");
				
				public static void awardAdvancement(ServerPlayer player, ResourceLocation id) {
    if (player.server == null) return;
    AdvancementHolder holder = player.server.getAdvancements().get(id);
    if (holder == null) return;

    var progress = player.getAdvancements().getOrStartProgress(holder);
    if (progress.isDone()) return;

    for (String criterion : progress.getRemainingCriteria()) {
        player.getAdvancements().award(holder, criterion);
    }
}

}
