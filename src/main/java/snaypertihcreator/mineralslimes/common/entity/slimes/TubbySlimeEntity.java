package snaypertihcreator.mineralslimes.common.entity.slimes;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;
import static snaypertihcreator.mineralslimes.common.slime.SlimeGenetics.pure;

public class TubbySlimeEntity extends AbstractSlimeEntity{
    public TubbySlimeEntity(EntityType<? extends TubbySlimeEntity> entityType, Level level) {
        super(entityType, level);
        setGenetics(pure(modLoc("tubby")));
    }
}
