package snaypertihcreator.mineralslimes.datagen.extra.wiki;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;

public class GuideMeMarkdownBuilder<SELF extends GuideMeMarkdownBuilder<SELF>> extends MDBuilder<SELF> {

    protected final Map<String, Object> navigation = new LinkedHashMap<>();
    protected final List<String> targetItemIds = new ArrayList<>();
    protected final List<String> categories = new ArrayList<>();

    public static @NotNull GuideMeMarkdownBuilder<?> create() {
        return new Plain();
    }

    public static final class Plain extends GuideMeMarkdownBuilder<Plain> {}

    public static @NotNull String idOf(@NotNull ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem()).toString();
    }

    public static @NotNull String idOf(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    public static @NotNull String idOf(EntityType<?> entityType) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entityType).toString();
    }

    public static String idOf(@NotNull Holder<?> holder) {
        return holder.unwrapKey().map(k -> k.location().toString()).orElse("");
    }

    public SELF navTitle(String title) {
        navigation.put("title", title);
        return self();
    }

    public SELF navIcon(ItemLike item) {
        navigation.put("icon", idOf(item));
        return self();
    }

    public SELF navParent(@NotNull String parentPageRelativePath) {
        String clean = parentPageRelativePath.endsWith(".md") ? parentPageRelativePath : parentPageRelativePath + ".md";
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        navigation.put("parent", clean);
        return self();
    }

    public SELF navPosition(int position) {
        navigation.put("position", position);
        return self();
    }

    public SELF navMaxDepth(int maxDepth) {
        navigation.put("max_depth", maxDepth);
        return self();
    }

    public SELF targetItems(ItemLike @NotNull ... items) {
        for (ItemLike item : items) this.targetItemIds.add(idOf(item));
        return self();
    }

    public SELF categories(String... categoryNames) {
        Collections.addAll(this.categories, categoryNames);
        return self();
    }

    public SELF itemLink(ItemLike item) {
        return itemLink(item, false, null);
    }

    public SELF itemLink(ItemLike item, boolean optional, @Nullable String fallback) {
        return element(sb -> {
            sb.append("<ItemLink id=\"").append(idOf(item)).append("\"");
            if (optional) sb.append(" optional={true}");
            if (fallback != null) sb.append(" fallback=\"").append(fallback).append("\"");
            sb.append(" />");
        });
    }

    public SELF itemImage(ItemLike item) {
        return itemImage(item, 1.0f, null);
    }

    public SELF itemImage(ItemLike item, float scale, @Nullable String floatAlign) {
        return element(sb -> {
            sb.append("<ItemImage id=\"").append(idOf(item)).append("\"");
            if (scale != 1.0f) sb.append(" scale=\"").append(scale).append("\"");
            if (floatAlign != null) sb.append(" float=\"").append(floatAlign).append("\"");
            sb.append(" />");
        });
    }

    public SELF blockImage(Block block) {
        return blockImage(block, 1.0f, null, "isometric-north-east");
    }

    public SELF blockImage(Block block, float scale, @Nullable String floatAlign, String perspective) {
        return element(sb -> {
            sb.append("<BlockImage id=\"").append(idOf(block)).append("\"");
            if (scale != 1.0f) sb.append(" scale=\"").append(scale).append("\"");
            if (floatAlign != null) sb.append(" float=\"").append(floatAlign).append("\"");
            if (!"isometric-north-east".equals(perspective)) sb.append(" perspective=\"").append(perspective).append("\"");
            sb.append(" />");
        });
    }

    public SELF itemGrid(ItemLike... items) {
        return element(sb -> {
            sb.append("<ItemGrid>\n");
            for (ItemLike item : items) {
                sb.append("    <ItemIcon id=\"").append(idOf(item)).append("\" />\n");
            }
            sb.append("</ItemGrid>\n\n");
        });
    }

    public SELF recipeFor(ItemLike item) {
        return element(sb -> sb.append("<RecipeFor id=\"").append(idOf(item)).append("\" />\n\n"));
    }

    public SELF recipesFor(ItemLike item) {
        return element(sb -> sb.append("<RecipesFor id=\"").append(idOf(item)).append("\" />\n\n"));
    }

    public SELF recipe(ResourceLocation recipeId) {
        return element(sb -> sb.append("<Recipe id=\"").append(recipeId).append("\" />\n\n"));
    }

    public SELF recipe(@NotNull RecipeHolder<?> recipe) {
        return recipe(recipe.id());
    }

    public SELF row(int gap, String alignItems, boolean fullWidth, Consumer<GuideMeMarkdownBuilder<?>> inner) {
        return element(sb -> {
            sb.append("<Row");
            if (gap != 5) sb.append(" gap=\"").append(gap).append("\"");
            if (alignItems != null) sb.append(" alignItems=\"").append(alignItems).append("\"");
            if (fullWidth) sb.append(" fullWidth={true}");
            sb.append(">\n");

            GuideMeMarkdownBuilder<?> sub = GuideMeMarkdownBuilder.create();
            inner.accept(sub);
            sb.append(sub.render());

            sb.append("</Row>\n\n");
        });
    }

    public SELF subPages(boolean alphabetical, boolean icons) {
        return element(sb -> {
            sb.append("<SubPages");
            if (alphabetical) sb.append(" alphabetical={true}");
            if (icons) sb.append(" icons={true}");
            sb.append(" />\n\n");
        });
    }

    public SELF categoryIndex(String category) {
        return element(sb -> sb.append("<CategoryIndex category=\"").append(category).append("\" />\n\n"));
    }

    public SELF optionalSection(String modId, Consumer<GuideMeMarkdownBuilder<?>> inner) {
        return element(sb -> {
            sb.append("<OptionalSection modId=\"").append(modId).append("\">\n");
            GuideMeMarkdownBuilder<?> sub = GuideMeMarkdownBuilder.create();
            inner.accept(sub);
            sb.append(sub.render());
            sb.append("</OptionalSection>\n\n");
        });
    }

    public SELF comment(String comment) {
        return element(sb -> sb.append("{/* ").append(comment).append(" */}\n\n"));
    }

    public SELF playerName() {
        return element(sb -> sb.append("<PlayerName />"));
    }

    public SELF keyBind(String keyTranslationId) {
        return element(sb -> sb.append("<KeyBind id=\"").append(keyTranslationId).append("\" />"));
    }

    public SELF gameScene(double zoom, Consumer<GameSceneBuilder<?>> sceneConsumer) {
        return gameScene(zoom, null, false, sceneConsumer);
    }

    public SELF gameScene(double zoom, @Nullable String backgroundColor, boolean interactive, Consumer<GameSceneBuilder<?>> sceneConsumer) {
        GameSceneBuilder<?> scene = new GameSceneBuilder<>(zoom, backgroundColor, interactive);
        sceneConsumer.accept(scene);
        return element(scene::appendTo);
    }

    @Override
    public String render() {
        StringBuilder sb = new StringBuilder();
        boolean hasFrontmatter = !navigation.isEmpty() || !targetItemIds.isEmpty() || !categories.isEmpty();

        if (hasFrontmatter) {
            sb.append("---\n");

            if (!navigation.isEmpty()) {
                sb.append("navigation:\n");
                navigation.forEach((k, v) -> sb.append("  ").append(k).append(": ").append(v).append("\n"));
            }

            if (!targetItemIds.isEmpty()) {
                sb.append("item_ids:\n");
                for (String itemId : targetItemIds) {
                    sb.append("  - ").append(itemId).append("\n");
                }
            }

            if (!categories.isEmpty()) {
                sb.append("categories:\n");
                for (String cat : categories) {
                    sb.append("  - ").append(cat).append("\n");
                }
            }

            sb.append("---\n\n");
        }

        return sb.append(this.document.render()).toString();
    }
}