package snaypertihcreator.mineralslimes.datagen;

import net.minecraft.data.PackOutput;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.datagen.extra.AnimationsSearch;

public class ModAnimationsSearch extends AnimationsSearch {
    public ModAnimationsSearch(PackOutput output) {
        super(output, MineralSlimes.MODID);
        addSearchFolder("textures/entity");
        addSearchFolder("textures/item/vak_pak");
    }
}
