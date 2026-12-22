package snaypertihcreator.mineralslimes.common.vakpak.vacuum;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;

import javax.annotation.Nullable;

public final class BlockVacuumContext extends VPVacuumContext {
    private final BlockPos pos;
    private final BlockState state;
    private final Vec3 hitLocation;

    public BlockVacuumContext(Player player, Level level, BlockPos pos, BlockState state, UpgradesLikes.VakPakUpgradesView upgrades) {
        this(player, level, pos, state, upgrades, null);
    }

    public BlockVacuumContext(Player player, Level level, BlockPos pos, BlockState state, UpgradesLikes.VakPakUpgradesView upgrades, @Nullable Vec3 hitLocation) {
        super(player, level, upgrades);
        this.pos = pos;
        this.state = state;
        this.hitLocation = hitLocation;
    }

    public BlockPos getPos() { return pos; }
    public BlockState getState() { return state; }
    public Vec3 getHitLocation() { return hitLocation; }

    public boolean harvest(Runnable action) {
        return withUpgrade(ModUpgradeTypes.WORLD_HARVEST, action);
    }
}
