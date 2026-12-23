package snaypertihcreator.mineralslimes.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.items.ModItems;
import snaypertihcreator.mineralslimes.common.items.VakPakItem;
import snaypertihcreator.mineralslimes.common.recipes.VakPakUpgradeRecipe;

public class VakPakUpgradeCategory implements IRecipeCategory<VakPakUpgradeRecipe> {
    public static final RecipeType<VakPakUpgradeRecipe> TYPE =
            RecipeType.create(MineralSlimes.MODID, "vakpak_upgrade", VakPakUpgradeRecipe.class);
    public static final Component TITLE = Component.translatable("jei.mineralslimes.vakpak_upgrade");

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawableStatic slotDrawable;
    private final IDrawableStatic arrowDrawable;

    public VakPakUpgradeCategory(@NotNull IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(120, 60);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, ModItems.VAK_PAK.toStack());
        this.slotDrawable = guiHelper.getSlotDrawable();
        this.arrowDrawable = guiHelper.getRecipeArrow();
    }

    @Override
    public @NotNull RecipeType<VakPakUpgradeRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public @NotNull Component getTitle() {
        return TITLE;
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, @NotNull VakPakUpgradeRecipe recipe, @NotNull IFocusGroup focuses) {
        int startX = 2;
        int startY = 3;
        int slotSize = 18;

        ItemStack inputVakPak = prepareInputVakPak(recipe);

        builder.addSlot(RecipeIngredientRole.INPUT, startX, startY)
                .addItemStack(inputVakPak)
                .setBackground(this.slotDrawable, -1, -1);

        for (int i = 0; i < recipe.ingredients().size(); i++) {
            Ingredient ingredient = recipe.ingredients().get(i);
            int gridIdx = i + 1;
            int col = gridIdx % 3;
            int row = gridIdx / 3;

            builder.addSlot(RecipeIngredientRole.INPUT, startX + col * slotSize, startY + row * slotSize)
                    .addIngredients(ingredient)
                    .setBackground(this.slotDrawable, -1, -1);
        }

        ItemStack outputVakPak = prepareOutputVakPak(recipe, inputVakPak);

        builder.addSlot(RecipeIngredientRole.OUTPUT, 94, startY + slotSize).addItemStack(outputVakPak).setBackground(this.slotDrawable, -1, -1);
    }

    private static @NotNull ItemStack prepareInputVakPak(VakPakUpgradeRecipe recipe) {
        ItemStack stack = ModItems.VAK_PAK.toStack();
        VakPakItem.UPGRADES.edit(stack, upgrades -> {
            for (VakPakUpgradeRecipe.UpgradeRequirement req : recipe.requirements()) {
                while (upgrades.level(req.upgrade()) < req.level()) {
                    upgrades.addLevel(req.upgrade());
                }
            }
        });
        VakPakItem.refreshInventory(stack);
        return stack;
    }

    private static @NotNull ItemStack prepareOutputVakPak(VakPakUpgradeRecipe recipe, @NotNull ItemStack baseInput) {
        ItemStack result = baseInput.copy();
        VakPakItem.UPGRADES.edit(result, upgrades -> {
            for (int i = 0; i < recipe.levels(); i++) {
                upgrades.addLevel(recipe.upgrade());
            }
        });
        VakPakItem.refreshInventory(result);
        return result;
    }

    @Override
    public void draw(@NotNull VakPakUpgradeRecipe recipe, @NotNull IRecipeSlotsView recipeSlotsView, @NotNull GuiGraphics guiGraphics, double mouseX, double mouseY) {
        this.arrowDrawable.draw(guiGraphics, 62, 20);
    }

    @Override
    public @NotNull IDrawable getBackground() {
        return this.background;
    }
}
