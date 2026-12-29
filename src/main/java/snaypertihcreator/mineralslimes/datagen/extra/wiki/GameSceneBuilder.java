package snaypertihcreator.mineralslimes.datagen.extra.wiki;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;

import static snaypertihcreator.mineralslimes.datagen.extra.wiki.GuideMeMarkdownBuilder.idOf;

@SuppressWarnings("unchecked")
public class GameSceneBuilder<SELF extends GameSceneBuilder<SELF>> {
    protected final double zoom;
    protected final @Nullable String background;
    protected final boolean interactive;
    protected final StringBuilder content = new StringBuilder();

    public GameSceneBuilder(double zoom, @Nullable String background, boolean interactive) {
        this.zoom = zoom;
        this.background = background;
        this.interactive = interactive;
    }

    protected SELF self() {
        return (SELF) this;
    }

    @Contract("_, _, _ -> new")
    public static @NotNull GameSceneBuilder<?> create(double zoom, @Nullable String background, boolean interactive) {
        return new GameSceneBuilder<>(zoom, background, interactive);
    }

    public SELF importStructure(@NotNull String src) {
        content.append("    <ImportStructure src=\"").append(src).append("\" />\n");
        return self();
    }

    public SELF block(@NotNull Block block, int x, int y, int z) {
        return block(block.defaultBlockState(), x, y, z);
    }

    public SELF block(@NotNull BlockState state, int x, int y, int z) {
        content.append("    <Block id=\"").append(idOf(state.getBlock())).append("\"")
                .append(" x=\"").append(x).append("\"")
                .append(" y=\"").append(y).append("\"")
                .append(" z=\"").append(z).append("\"");

        for (Map.Entry<Property<?>, Comparable<?>> entry : state.getValues().entrySet()) {
            content.append(" p:").append(entry.getKey().getName())
                    .append("=\"").append(entry.getValue().toString().toLowerCase(Locale.ROOT)).append("\"");
        }

        content.append(" />\n");
        return self();
    }

    public SELF fill(@NotNull Block block, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    block(block, x, y, z);
                }
            }
        }
        return self();
    }

    public SELF entity(@NotNull EntityType<?> entityType, double x, double y, double z) {
        return entity(entityType, x, y, z, 0.0f, null);
    }

    public SELF entity(@NotNull EntityType<?> entityType, double x, double y, double z, float rotY, @Nullable String nbt) {
        content.append("    <Entity id=\"").append(idOf(entityType)).append("\"")
                .append(" x=\"").append(x).append("\"")
                .append(" y=\"").append(y).append("\"")
                .append(" z=\"").append(z).append("\"")
                .append(" rotationY=\"").append(rotY).append("\"");
        if (nbt != null) content.append(" data=\"").append(nbt.replace("\"", "&quot;")).append("\"");
        content.append(" />\n");
        return self();
    }

    public SELF isometricCamera(float yaw, float pitch) {
        content.append("    <IsometricCamera yaw=\"").append(yaw).append("\" pitch=\"").append(pitch).append("\" />\n");
        return self();
    }

    public SELF blockAnnotation(int x, int y, int z, @NotNull String hexColor, @NotNull String tooltip) {
        content.append("    <BlockAnnotation x=\"").append(x).append("\" y=\"").append(y).append("\" z=\"").append(z)
                .append("\" color=\"").append(hexColor).append("\">\n")
                .append("        ").append(tooltip).append("\n")
                .append("    </BlockAnnotation>\n");
        return self();
    }

    public void appendTo(@NotNull StringBuilder sb) {
        sb.append("<GameScene zoom=\"").append(this.zoom).append("\"");
        if (this.background != null) sb.append(" background=\"").append(this.background).append("\"");
        if (this.interactive) sb.append(" interactive={true}"); // БЫЛО interactive="true"
        sb.append(">\n").append(this.content).append("</GameScene>\n\n");
    }
}