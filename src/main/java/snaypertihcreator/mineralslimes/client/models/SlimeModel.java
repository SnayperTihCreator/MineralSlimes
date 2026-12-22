package snaypertihcreator.mineralslimes.client.models;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.client.appearance.SlimeAppearanceManager;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import software.bernie.geckolib.renderer.GeoRenderer;

import javax.annotation.Nullable;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

public class SlimeModel<T extends AbstractSlimeEntity> extends BaseModel<T> {
    private final ResourceLocation legacyModel;
    private final ResourceLocation legacyAnimations;
    private final ResourceLocation legacyTexture;

    public SlimeModel(String modelKey) {
        this.legacyModel = modLoc("geo/entity/%s.geo.json".formatted(modelKey));
        this.legacyTexture = modLoc("textures/entity/%s.png".formatted(modelKey));
        this.legacyAnimations = modLoc("animations/entity/%s.animation.json".formatted(modelKey));
    }

    @Override
    public ResourceLocation getModelResource(@NotNull T slime, @Nullable GeoRenderer<T> r) {
        if (slime.slimeType().legacyRender() && !slime.isLargo()) return this.legacyModel;
        var appearance = SlimeAppearanceManager.get().getAppearance(slime.getGenetics());
        return appearance.modelLocation();
    }

    @Override
    public ResourceLocation getTextureResource(@NotNull T slime, @Nullable GeoRenderer<T> r) {
        if (slime.slimeType().legacyRender() && !slime.isLargo()) {
            return this.legacyTexture;
        }
        return SlimeAppearanceManager.get().getAppearance(slime.getGenetics()).bodyTexture();
    }

    @Override
    public ResourceLocation getAnimationResource(T slime) {
        return this.legacyAnimations;
    }
}