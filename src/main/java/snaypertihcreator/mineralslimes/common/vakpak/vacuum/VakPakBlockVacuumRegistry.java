package snaypertihcreator.mineralslimes.common.vakpak.vacuum;



import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

public final class VakPakBlockVacuumRegistry {
    private VakPakBlockVacuumRegistry() {}

    private static final Map<Block, VPVacuumContext.IVPVacuumReactableBlock> HANDLERS = new IdentityHashMap<>();

    public static void register(Block block, VPVacuumContext.IVPVacuumReactableBlock handler) {
        if (HANDLERS.putIfAbsent(block, handler) != null)
            throw new IllegalStateException("Handler already registered for block: " + block);
    }

    @Nullable
    public static VPVacuumContext.IVPVacuumReactableBlock get(Block block) {
        return HANDLERS.get(block);
    }

}
