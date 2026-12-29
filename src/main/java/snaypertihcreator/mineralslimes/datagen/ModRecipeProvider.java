package snaypertihcreator.mineralslimes.datagen;

import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.recipes.VakPakUpgradeRecipe;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.items.ModItems;

import java.util.concurrent.CompletableFuture;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(@NotNull RecipeOutput output) {
        VakPakUpgradeRecipe.builder(ModUpgradeTypes.LIQUID_SLOT).level(1)
                .ingredient(Items.WATER_BUCKET)
                .save(modLoc("vakpak_upgrade/liquid_slot"), output);

        VakPakUpgradeRecipe.builder(ModUpgradeTypes.STRONG_VACUUMING).level(1)
                .ingredient(Items.GLOWSTONE_DUST)
                .save(modLoc("vakpak_upgrade/strong_vacuming1"), output);

        VakPakUpgradeRecipe.builder(ModUpgradeTypes.STRONG_VACUUMING).level(2)
                .ingredient(ModItems.QUANTUM_PLORT)
                .save(modLoc("vakpak_upgrade/strong_vacuming2"), output);

        VakPakUpgradeRecipe.builder(ModUpgradeTypes.SAFE_VACUUMING).level(1)
                .ingredient(Items.FERMENTED_SPIDER_EYE)
                .require(ModUpgradeTypes.STRONG_VACUUMING, 1)
                .save(modLoc("vakpak_upgrade/safe_vacuming"), output);

        VakPakUpgradeRecipe.builder(ModUpgradeTypes.SLOT_STACK).level(1)
                .ingredient(Items.CHEST)
                .save(modLoc("vakpak_upgrade/slot_stack1"), output);

        VakPakUpgradeRecipe.builder(ModUpgradeTypes.EVERY_VACUUMING).level(1)
                .ingredient(Items.SHULKER_BOX)
                .save(modLoc("vakpak_upgrade/every_vacuming"), output);
    }
}
