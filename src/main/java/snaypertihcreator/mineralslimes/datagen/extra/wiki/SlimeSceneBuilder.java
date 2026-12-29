package snaypertihcreator.mineralslimes.datagen.extra.wiki;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;

public class SlimeSceneBuilder extends GameSceneBuilder<SlimeSceneBuilder> {

    public SlimeSceneBuilder(double zoom, @Nullable String background, boolean interactive) {
        super(zoom, background, interactive);
    }

    public SlimeSceneBuilder slime(@NotNull ModSlimes.Entry<?> entry) {
        return slime(entry.slimeType());
    }

    public SlimeSceneBuilder slime(@NotNull ModSlimes.Entry<?> entry, float x, float y, float z) {
        return slime(entry.slimeType(), x, y, z, -90.0f);
    }

    public SlimeSceneBuilder slime(@NotNull SlimeType slimeType) {
        return slime(slimeType.id(), 0.5f, 0.0f, 0.5f, -90.0f, 0.0f, 0.75f, 100.0f, 100.0f, null);
    }

    public SlimeSceneBuilder slime(@NotNull SlimeType slimeType, float x, float y, float z, float rotY) {
        return slime(slimeType.id(), x, y, z, rotY, 0.0f, 0.75f, 100.0f, 100.0f, null);
    }

    public SlimeSceneBuilder slime(@NotNull ResourceLocation slimeId) {
        return slime(slimeId, 0.5f, 0.0f, 0.5f, -90.0f, 0.0f, 0.75f, 100.0f, 100.0f, null);
    }

    public SlimeSceneBuilder slime(@NotNull ResourceLocation slimeId, float x, float y, float z, float rotationY, float rotationX, float scale, float width, float height, @Nullable CompoundTag nbt) {
        content.append("    <SlimeScene id=\"").append(slimeId).append("\"")
                .append(" x=\"").append(x).append("\"")
                .append(" y=\"").append(y).append("\"")
                .append(" z=\"").append(z).append("\"");

        if (rotationY != -90.0f) content.append(" rotationY=\"").append(rotationY).append("\"");
        if (rotationX != 0.0f) content.append(" rotationX=\"").append(rotationX).append("\"");
        if (scale != 0.75f) content.append(" scale=\"").append(scale).append("\"");
        if (width != 100.0f) content.append(" width=\"").append(width).append("\"");
        if (height != 100.0f) content.append(" height=\"").append(height).append("\"");

        if (nbt != null && !nbt.isEmpty())
            content.append(" data=\"").append(nbt.getAsString().replace("\"", "&quot;")).append("\"");
        content.append(" />\n");
        return this;
    }
}