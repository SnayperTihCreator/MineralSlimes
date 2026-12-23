package snaypertihcreator.mineralslimes.datagen.lang;

import net.minecraft.data.PackOutput;
import snaypertihcreator.mineralslimes.LangKeys;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.client.hub.VakPakHud;
import snaypertihcreator.mineralslimes.common.blocks.ModBlocks;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.fence.ModPartTypes;
import snaypertihcreator.mineralslimes.common.guide.SlimeContextTag;
import snaypertihcreator.mineralslimes.common.vakpak.inventory.VakPakSlotWater;
import snaypertihcreator.mineralslimes.common.items.ModCreativeTabs;
import snaypertihcreator.mineralslimes.common.items.ModItems;
import snaypertihcreator.mineralslimes.common.vakpak.inventory.VakPakSlotEmpty;
import snaypertihcreator.mineralslimes.common.vakpak.inventory.VakPakSlotEntity;
import snaypertihcreator.mineralslimes.common.slime.Diet;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.compat.jei.MineralSlimesJeiPlugin;
import snaypertihcreator.mineralslimes.compat.jei.VakPakUpgradeCategory;
import snaypertihcreator.mineralslimes.datagen.extra.CustomLangProvider;

public class ModEnLangProvider extends CustomLangProvider {
    public ModEnLangProvider(PackOutput output) {
        super(output, MineralSlimes.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add(ModItems.PINK_PLORT.get(), "Pink Plort");
        add(ModItems.ROCKY_PLORT.get(), "Rocky Plort");
        add(ModItems.TUBBY_PLORT.get(), "Tubby Plort");
        add(ModItems.QUANTUM_PLORT.get(), "Quantum Plort");

        add(ModItems.ODD_ONION.get(), "Odd Onion");
        add(ModItems.CUBERRY.get(), "Cuberry");
        add(ModItems.MINT_MANGO.get(), "Mint Mango");
        add(ModItems.PRICKLE_PEAR.get(), "Prickle Pear");
        add(ModItems.OCA_OCA.get(), "Oca Oca");
        add(ModItems.PHASE_LEMON.get(), "Phase Lemon");
        add(ModItems.POLARICHERRY.get(), "Polaricherry");

        add(ModItems.VAK_PAK.get(), "Vak-Pak");

        add(Diet.NONE.getDisplayName(), "None");
        add(Diet.MEAT.getDisplayName(), "Meat");
        add(Diet.VEGGIE.getDisplayName(), "Veggies");
        add(Diet.FRUIT.getDisplayName(), "Fruit");
        add(Diet.NECTAR.getDisplayName(), "Nectar");
        add(Diet.WATER.getDisplayName(), "Water");
        add(Diet.ASH.getDisplayName(), "Ash");

        add(VakPakHud.DISPLAY_KEY, "Hotbar scroll capture");
        add(VakPakHud.DISPLAY_CATEGORY, "Mineral Slimes");
        add(VakPakSlotEmpty.DISPLAY_NAME, "Empty");
        add(VakPakSlotEntity.UNKNOWN_ENTITY, "Unnamed Entity");
        add(VakPakSlotWater.DISPLAY_NAME, "Water (%s/%s)");
        add(LangKeys.ShiftInfo, "Press Shift for detailed info");

        for (var holder: ModUpgradeTypes.all()){
            addUpgrade(holder.displayName(), holder.levelName(0), switch (holder.id().getPath()){
                case "slot_stack"   -> "Slot Stack";
                case "slot_count"   -> "Slot Count";
                case "liquid_slot"  -> "Liquid Slot";
                case "world_harvest" -> "World Harvest";
                case "pulse_wave"   -> "Pulse Wave";
                case "loot_mul"     -> "Loot Multiplier";
								case "strong_vacuuming" -> "Strong Vacuuming";
								case "safe_vacuuming"		-> "Safe Vacuuming";
								case "every_vacuuming"	-> "Every Vacuuming";
                default -> "Unknown";
            });
        }

        add(ModBlocks.INDUCTOR.get(), "Inductor");
        add(ModPartTypes.EMITTER_PART, "Emitter");

        add(ModSlimes.PINK.slimeType().displayName(), "Pink Slime");
        add(ModSlimes.ROCKY.slimeType().displayName(), "Rocky Slime");
        add(ModSlimes.TUBBY.slimeType().displayName(), "Tubby Slime");
        add(ModSlimes.QUANTUM.slimeType().displayName(), "Quantum Slime");
        add(ModSlimes.PUDDLE.slimeType().displayName(), "Pubble Slime");

        add(ModCreativeTabs.PLORT_TAB.get().getDisplayName(), "Plorts");
        add(ModCreativeTabs.SLIMES_TAB.get().getDisplayName(), "Slimes");
        add(SlimeContextTag.LIKE_FOODS_NONE, "None");


				add("advancement.mineralslimes.root.title", "Mineral Slimes");
				add("advancement.mineralslimes.root.description", "Your own ranch!");
				add("advancement.mineralslimes.unsafe_spider.title", "Safety? Never heard of it");
add("advancement.mineralslimes.unsafe_spider.description", "Kill spider with Vak-Pak while vacuuming it with 'Strong Vacuuming'");
add("advancement.mineralslimes.safe_upgrade.title", "Safety? It's my middle name");
add("advancement.mineralslimes.safe_upgrade.description", "Install the safe vacuuming upgrade on the Vak-Pak");

        add(VakPakUpgradeCategory.TITLE, "VakPak Upgrades");
    }
}
