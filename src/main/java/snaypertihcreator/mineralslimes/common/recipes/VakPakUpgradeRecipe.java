package snaypertihcreator.mineralslimes.common.recipes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.items.ModItems;
import snaypertihcreator.mineralslimes.common.items.VakPakItem;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.UpgradesLikes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.VakPakUpgradeType;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.VakPakUpgrades;

import java.util.ArrayList;
import java.util.List;

public record VakPakUpgradeRecipe(
        List<Ingredient> ingredients,
        UpgradesLikes.VakPakUpgradeLike upgrade,
        int levels,
        List<UpgradeRequirement> requirements
) implements CraftingRecipe {

    public static final MapCodec<VakPakUpgradeRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients")
                    .forGetter(r -> r.ingredients),
            VakPakUpgradeType.CODEC.fieldOf("upgrade")
                    .forGetter(r -> r.upgrade.getType()),
            Codec.intRange(1, 5).optionalFieldOf("levels", 1)
                    .forGetter(r -> r.levels),
            UpgradeRequirement.CODEC.listOf().optionalFieldOf("requirements", List.of())
                    .forGetter(r -> r.requirements)
    ).apply(inst, VakPakUpgradeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, VakPakUpgradeRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()),
                    r -> r.ingredients,
                    VakPakUpgradeType.STREAM_CODEC,
                    r -> r.upgrade.getType(),
                    ByteBufCodecs.VAR_INT,
                    r -> r.levels,
                    UpgradeRequirement.STREAM_CODEC.apply(ByteBufCodecs.list()),
                    r -> r.requirements,
                    VakPakUpgradeRecipe::new
            );

    public record UpgradeRequirement(UpgradesLikes.VakPakUpgradeLike upgrade, int level) {
        public static final Codec<UpgradeRequirement> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                VakPakUpgradeType.CODEC.fieldOf("upgrade").forGetter(r -> r.upgrade.getType()),
                Codec.intRange(1, 5).fieldOf("level").forGetter(UpgradeRequirement::level)
        ).apply(inst, UpgradeRequirement::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, UpgradeRequirement> STREAM_CODEC =
                StreamCodec.composite(VakPakUpgradeType.STREAM_CODEC, r -> r.upgrade.getType(),
                        ByteBufCodecs.VAR_INT, UpgradeRequirement::level, UpgradeRequirement::new
                );
    }

    public VakPakUpgradeRecipe(List<Ingredient> ingredients, UpgradesLikes.VakPakUpgradeLike upgrade, int levels, List<UpgradeRequirement> requirements) {
        this.ingredients = List.copyOf(ingredients);
        this.upgrade = upgrade;
        this.levels = levels;
        this.requirements = List.copyOf(requirements);
    }

    @Override
    public boolean matches(CraftingInput input, @NotNull Level level) {
        ItemStack vakpak = ItemStack.EMPTY;
        List<ItemStack> others = new ArrayList<>();

        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;

            if (stack.getItem() instanceof VakPakItem) {
                if (!vakpak.isEmpty()) return false;
                vakpak = stack;
            } else {
                others.add(stack);
            }
        }

        if (vakpak.isEmpty() || others.size() != ingredients.size()) return false;

        boolean[] used = new boolean[ingredients.size()];
        for (ItemStack other : others) {
            boolean matched = false;
            for (int j = 0; j < ingredients.size(); j++) {
                if (used[j] || !ingredients.get(j).test(other)) continue;
                used[j] = true;
                matched = true;
                break;
            }
            if (!matched) return false;
        }

        VakPakUpgrades current = VakPakItem.UPGRADES.getOrDefault(vakpak);
        int currentLevel = current.level(upgrade);
				
				if (requirements.isEmpty() && currentLevel > 0 && upgrade.getType().equals(ModUpgradeTypes.STRONG_VACUUMING.getType())) {
				    return false;
				}

        if (levels != 1) return false;

        if (currentLevel + levels > upgrade.getType().maxLevel())
            return false;

        for (UpgradeRequirement requirement : requirements) {
            if (current.level(requirement.upgrade()) < requirement.level())
                return false;
        }

        return true;
    }

    @Override
    public @NotNull ItemStack assemble(CraftingInput input, HolderLookup.@NotNull Provider registries) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);

            if (!(stack.getItem() instanceof VakPakItem)) continue;

            ItemStack result = stack.copy();

            VakPakItem.UPGRADES.edit(result, upgrades -> {
                for (int j = 0; j < levels; j++) {
                    upgrades.addLevel(upgrade);
                }
            });

            VakPakItem.refreshInventory(result);
            return result;
        }

        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingInput input) {
        return CraftingRecipe.super.getRemainingItems(input);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= ingredients.size() + 1;
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return ModItems.VAK_PAK.toStack();
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.VAKPAK_UPGRADE_SERIALIZER.get();
    }

    @Override
    public @NotNull String getGroup() {
        return "vakpak_upgrade";
    }

    @Override
    public @NotNull CraftingBookCategory category() {
        return CraftingBookCategory.EQUIPMENT;
    }
}
