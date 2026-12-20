package snaypertihcreator.mineralslimes.common.vakpak.inventory;

import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.BlockVacuumContext;
import snaypertihcreator.mineralslimes.common.vakpak.vacuum.EntityVacuumContext;

import java.util.List;

public final class InventoryLikes {
    private InventoryLikes() {}

    public interface VakPakInventoryView {
        List<VakPakSlot> slots();
        int selectedIndex();
        VakPakSlot peekSelected();
        VakPakSlot getSlot(int index);
        int size();
    }

    public interface VakPakInventoryMutable extends VakPakInventoryView {
        @SuppressWarnings("UnusedReturnValue")
        boolean updateForUpgrades(@Nullable UpgradesLikes.VakPakUpgradesView upgrades);
        boolean tryVacuumEntity(EntityVacuumContext ctx);
        boolean tryVacuumBlock(BlockVacuumContext ctx);
        void clearSelected();
        void selectNext();
        void selectPrev();
    }

    public interface VakPakSlotCapacity {
        int count(VakPakSlotType type);
    }
}
