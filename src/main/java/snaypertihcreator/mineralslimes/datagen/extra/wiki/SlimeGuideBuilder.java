package snaypertihcreator.mineralslimes.datagen.extra.wiki;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;

import java.util.List;
import java.util.function.Consumer;

public class SlimeGuideBuilder extends GuideMeMarkdownBuilder<SlimeGuideBuilder> {

    public static @NotNull SlimeGuideBuilder create() {
        return new SlimeGuideBuilder();
    }

    public SlimeGuideBuilder slimeContext(@NotNull ModSlimes.Entry<?> entry, @NotNull SlimeContextKey key) {
        return slimeContext(entry.slimeType().id(), key);
    }

    public SlimeGuideBuilder slimeContext(@NotNull SlimeType slimeType, @NotNull SlimeContextKey key) {
        return slimeContext(slimeType.id(), key);
    }

    public SlimeGuideBuilder slimeContext(@NotNull ResourceLocation slimeId, @NotNull SlimeContextKey key) {
        return element(sb -> sb.append("<SlimeContext id=\"")
                .append(slimeId)
                .append("\" key=\"")
                .append(key.getKey())
                .append("\" />"));
    }

    public SlimeGuideBuilder slimeName(@NotNull ModSlimes.Entry<?> entry) {
        return slimeContext(entry, SlimeContextKey.DISPLAY_NAME);
    }

    public SlimeGuideBuilder slimeTitle(@NotNull ModSlimes.Entry<?> entry) {
        return element(sb -> sb.append("# <SlimeContext id=\"")
                .append(entry.slimeType().id())
                .append("\" key=\"displayName\" />\n\n"));
    }

    public SlimeGuideBuilder tableBorderless() {
        return element(sb -> sb.append("<TableBorderless />\n\n"));
    }

    public SlimeGuideBuilder tableBordered() {
        return element(sb -> sb.append("<TableBordered />\n\n"));
    }

    public SlimeGuideBuilder slimeDiet(@NotNull ModSlimes.Entry<?> entry) {
        return slimeContext(entry, SlimeContextKey.DIET_FLAGS);
    }

    public SlimeGuideBuilder slimeFavoriteFoods(@NotNull ModSlimes.Entry<?> entry) {
        return slimeContext(entry, SlimeContextKey.LIKE_FOODS);
    }

    public SlimeGuideBuilder slimeProducts(@NotNull ModSlimes.Entry<?> entry) {
        return slimeContext(entry, SlimeContextKey.PRODUCTS);
    }

    public SlimeGuideBuilder slimeScene(double zoom, Consumer<SlimeSceneBuilder> sceneConsumer) {
        return slimeScene(zoom, null, false, sceneConsumer);
    }

    public SlimeGuideBuilder slimeScene(double zoom, @Nullable String backgroundColor, boolean interactive, Consumer<SlimeSceneBuilder> sceneConsumer) {
        SlimeSceneBuilder scene = new SlimeSceneBuilder(zoom, backgroundColor, interactive);
        sceneConsumer.accept(scene);
        return element(scene::appendTo);
    }

    public SlimeGuideBuilder slimeShowcase(@NotNull ModSlimes.Entry<?> entry, double zoom) {
        return slimeScene(zoom, null, true, scene -> {
            scene.isometricCamera(45.0f, 20.0f);
            scene.slime(entry);
        });
    }

    public SlimeGuideBuilder setupSlimeNavigation(@NotNull ModSlimes.Entry<?> entry, String parentPage) {
        SlimeType type = entry.slimeType();
        navTitle(type.displayName().getString());
        navIcon(entry.iconEntity());
        navParent(parentPage);

        targetItems(entry.iconEntity());
        for (SlimeType.Product product : type.products()) {
            if (!product.isEmpty()) {
                targetItems(product.item().get());
            }
        }
        return this;
    }

    public SlimeGuideBuilder slimeInfoCard(@NotNull ModSlimes.Entry<?> entry) {
        ResourceLocation id = entry.slimeType().id();
        String idTag = "<SlimeContext id=\"" + id + "\" key=\"id\" />";
        String dietTag = "<SlimeContext id=\"" + id + "\" key=\"dietFlags\" />";
        String foodTag = "<SlimeContext id=\"" + id + "\" key=\"likeFoods\" />";
        String dropTag = "<SlimeContext id=\"" + id + "\" key=\"products\" />";

        return tableBorderless().table(
                List.of("Свойство", "Информация"),
                List.of(
                        List.of("ID", idTag),
                        List.of("Диета", dietTag),
                        List.of("Любимая еда", foodTag),
                        List.of("Производит", dropTag)
                )
        ).tableBordered();
    }

    public SlimeGuideBuilder slimePlortRecipes(@NotNull ModSlimes.Entry<?> entry) {
        for (SlimeType.Product product : entry.slimeType().products()) {
            if (!product.isEmpty()) {
                var item = product.item().get();
                h2("Использование: ").itemImage(item);
                recipesFor(item);
            }
        }
        return this;
    }
}