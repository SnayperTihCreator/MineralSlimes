package snaypertihcreator.mineralslimes.common.event;

import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.ModTags;
import snaypertihcreator.mineralslimes.common.blocks.PartHolderBlock;

@EventBusSubscriber(modid = MineralSlimes.MODID)
public class ModBlockEvents {
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.@NotNull RightClickBlock event) {
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (!(state.getBlock() instanceof PartHolderBlock)) return;
        if (!event.getItemStack().is(ModTags.Items.WRENCH)) return;

        event.setUseBlock(TriState.TRUE);
    }
}
