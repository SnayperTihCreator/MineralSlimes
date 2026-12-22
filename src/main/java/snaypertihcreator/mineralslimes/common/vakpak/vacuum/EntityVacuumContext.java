package snaypertihcreator.mineralslimes.common.vakpak.vacuum;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.VakPakUpgrades;

public final class EntityVacuumContext extends VPVacuumContext {
    private final Entity entity;
    private final Vec3 hitLocation;

    public EntityVacuumContext(Player player, Level level, Entity entity, VakPakUpgrades upgrades) {
        this(player, level, entity, upgrades, null);
    }

    public EntityVacuumContext(Player player, Level level, Entity entity, VakPakUpgrades upgrades, @Nullable Vec3 hitLocation) {
        super(player, level, upgrades);
        this.entity = entity;
        this.hitLocation = hitLocation;
    }

    public Entity getEntity() {
        return entity;
    }

    @Nullable
    public Vec3 getHitLocation() {
        return hitLocation;
    }

    public boolean isItemEntity(){
        return entity instanceof ItemEntity;
    }

    public boolean isNotEmptyItemEntity(){
        return isItemEntity() && !((ItemEntity)entity).getItem().isEmpty();
    }
}
