package snaypertihcreator.mineralslimes.datagen;

import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.recipes.VakPakUpgradeRecipe;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.items.ModItems;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(@NotNull RecipeOutput output) {
        output.accept(
                modLoc("vakpak_upgrade/liquid_slot"),
                new VakPakUpgradeRecipe(List.of(Ingredient.of(Items.WATER_BUCKET)), ModUpgradeTypes.LIQUID_SLOT, 1, List.of()),
                null
        );
	output.accept(
                modLoc("vakpak_upgrade/strong_vacuuming1"),
                new VakPakUpgradeRecipe(List.of(Ingredient.of(Items.GLOWSTONE_DUST)), ModUpgradeTypes.STRONG_VACUUMING, 1, List.of()),
                null // без advancement
        );
	output.accept(
                modLoc("vakpak_upgrade/strong_vacuuming2"),
                new VakPakUpgradeRecipe(List.of(Ingredient.of(snaypertihcreator.mineralslimes.common.items.ModItems.QUANTUM_PLORT)), ModUpgradeTypes.STRONG_VACUUMING, 1, List.of(new VakPakUpgradeRecipe.UpgradeRequirement(ModUpgradeTypes.STRONG_VACUUMING, 1))),
                null // без advancement
        );
	output.accept(
                modLoc("vakpak_upgrade/safe_vacuuming"),
                new VakPakUpgradeRecipe(List.of(Ingredient.of(Items.FERMENTED_SPIDER_EYE)), ModUpgradeTypes.SAFE_VACUUMING, 1, List.of(new VakPakUpgradeRecipe.UpgradeRequirement(ModUpgradeTypes.STRONG_VACUUMING, 1))),
                null // без advancement
        );
	output.accept(
        modLoc("vakpak_upgrade/slot_stack"),
        new VakPakUpgradeRecipe(List.of(Ingredient.of(Items.CHEST)), ModUpgradeTypes.SLOT_STACK, 1, List.of()),
        null
);
  output.accept(
        modLoc("vakpak_upgrade/every_vacuuming"),
        new VakPakUpgradeRecipe(List.of(Ingredient.of(Items.SHULKER_BOX)), ModUpgradeTypes.EVERY_VACUUMING, 1, List.of()),
        null
);

    }
}
