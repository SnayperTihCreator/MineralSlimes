package snaypertihcreator.mineralslimes.common.vakpak.vacuum;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.*;

import javax.annotation.Nullable;
import java.util.Objects;

@SuppressWarnings("unused")
public class VPVacuumContext {
    public enum Result { DEFAULT, ABSORBED, REFLECTED }

    private final Player player;
    private final Level level;
    private final UpgradesLikes.VakPakUpgradesView upgrades;

    private Result result = Result.DEFAULT;
    private boolean canceled = false;

    public VPVacuumContext(Player player, Level level, @Nullable UpgradesLikes.VakPakUpgradesView upgrades) {
        this.player = player;
        this.level = level;
        this.upgrades = upgrades == null ? VakPakUpgrades.empty() : upgrades;
    }

    public Player getPlayer() { return player; }
    public Level getLevel() { return level; }
    public UpgradesLikes.VakPakUpgradesView upgrades() { return upgrades; }

    public Result getResult() { return result; }
    public void setResult(@NotNull Result result) { this.result = Objects.requireNonNull(result); }
    public boolean isCanceled() { return canceled; }
    public void setCanceled(boolean c) { this.canceled = c; }
    public boolean isConsumed() { return canceled || result != Result.DEFAULT; }

    @Nullable
    public ServerLevel serverLevel() {
        return level instanceof ServerLevel sl ? sl : null;
    }

    public boolean hasUpgrade(UpgradesLikes.VakPakUpgradeLike type) {
        return upgrades.has(type);
    }

    public boolean withUpgrade(UpgradesLikes.VakPakUpgradeLike type, Runnable action) {
        if (!hasUpgrade(type)) return false;
        action.run();
        return true;
    }

    @FunctionalInterface
    public interface IVPVacuumReactableBlock {
        void onVakPakVacuum(BlockVacuumContext ctx);
    }
}
