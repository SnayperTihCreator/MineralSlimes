package snaypertihcreator.mineralslimes.mixin.client;

import guideme.document.block.table.LytTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import snaypertihcreator.mineralslimes.common.guide.LytTableExtension;

@Mixin(LytTable.class)
public abstract class LytTableMixin implements LytTableExtension {
    @Unique
    private boolean mineralslimes$borderless;

    @Override
    public boolean mineralslimes$isBorderless() {
        return mineralslimes$borderless;
    }

    @Override
    public void mineralslimes$setBorderless(boolean value) {
        mineralslimes$borderless = value;
    }
}
