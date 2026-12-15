package snaypertihcreator.mineralslimes.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.client.appearance.SlimeAppearanceManager;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import snaypertihcreator.mineralslimes.common.slime.FaceExpression;
import snaypertihcreator.mineralslimes.common.slime.LocomotionType;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.EnumMap;
import java.util.Map;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;
import static snaypertihcreator.mineralslimes.common.slime.FaceExpression.UvRect;

public class SlimeRenderer<T extends AbstractSlimeEntity> extends AbstractSlimeRenderer<T> {
    private static final String FACE = "face";
    private static final String COVER = "cover";
    private static final String CORE = "core";
    private static final float LARGO_SCALE = 1.53f;

    private static final ResourceLocation TEX_NORMAL = modLoc("textures/entity/mood/normal.png");
    private static final ResourceLocation DEFAULT_MOODS = modLoc("textures/entity/mood/default.png");
    private final ResourceLocation customMoods;

    private Map<FaceExpression, ResourceLocation> moods = null;
    private final int tint;


    @Contract("_ -> new")
    protected static @NotNull ResourceLocation getMood(String mood) {
        return modLoc("textures/entity/mood/%s.png".formatted(mood));
    }

    public SlimeRenderer(EntityRendererProvider.Context ctx, SlimeType type) {
        super(ctx, type);
        this.tint = type.tint();

        if (type.isUseUnion() == SlimeType.UnionFaceType.ONE) {
            this.moods = new EnumMap<>(FaceExpression.class);
            for (FaceExpression face : FaceExpression.values()) {
                handleCustomMood(type, face);
            }
        }

        if (type.isUseUnion() == SlimeType.UnionFaceType.CUSTOM){
            if (type.getCustomMoods().equals("all"))
                this.customMoods = getMood(type.id().getPath());
            else this.customMoods = getMood(type.getCustomMoods());
        } else this.customMoods = null;
    }

    private void handleCustomMood(@NotNull SlimeType type, @NotNull FaceExpression face) {
        String texId = type.moods().get(face.getTextureName());
        if (texId != null) this.moods.put(face, getMood(texId));
        else this.moods.put(face, getMood(face.getTextureName()));
    }

    private FaceExpression faceOf(@NotNull T slime) {
        FaceExpression kf = slime.animations().keyframeFace();
        if (kf != null) return kf;

        LocomotionType loco = slime.getLocomotion();
        if (loco == LocomotionType.ROLL || loco == LocomotionType.STALK)
            return FaceExpression.HUNGRY;

        return switch (slime.vitals().getState()) {
            case NORMAL           -> FaceExpression.HAPPY;
            case HUNGRY, AGITATED -> FaceExpression.HUNGRY;
        };
    }

    private @Nullable SlimeAppearanceManager.BoneFeatureData findFeatureData(
            @NotNull GeoBone bone,
            @NotNull SlimeAppearanceManager.ResolvedAppearance appearance) {
        GeoBone current = bone;
        while (current != null) {
            SlimeAppearanceManager.BoneFeatureData data = appearance.boneOverrides().get(current.getName());
            if (data != null) return data;
            current = current.getParent();
        }
        return null;
    }

    @SuppressWarnings("UnstableApiUsage")
    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.shadowRadius = entity.isLargo() ? (0.45f * LARGO_SCALE) : 0.45f;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public void actuallyRender(@NotNull PoseStack poseStack, @NotNull T animatable, BakedGeoModel model,
                               @Nullable RenderType renderType, MultiBufferSource bufferSource,
                               @Nullable VertexConsumer buffer, boolean isReRender, float partialTick,
                               int packedLight, int packedOverlay, int colour) {

        if (animatable.isLargo()) {
            poseStack.pushPose();
            poseStack.scale(LARGO_SCALE, LARGO_SCALE, LARGO_SCALE);
            super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer,
                    isReRender, partialTick, packedLight, packedOverlay, colour);
            poseStack.popPose();
        } else {
            super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer,
                    isReRender, partialTick, packedLight, packedOverlay, colour);
        }
    }

    @Override
    protected @Nullable RenderType getRenderTypeForBone(@NotNull GeoBone bone, T animatable, @Nullable ResourceLocation boneTexture) {
        boolean isLargo = animatable.isLargo();
        boolean useNewRender = !animatable.slimeType().legacyRender() || isLargo;

        if (useNewRender) {
            SlimeAppearanceManager.ResolvedAppearance appearance =
                    SlimeAppearanceManager.get().getAppearance(animatable.getGenetics());

            SlimeAppearanceManager.BoneFeatureData featData = findFeatureData(bone, appearance);
            if (featData != null) {
                ResourceLocation tex = boneTexture != null ? boneTexture : featData.texture();
                return featData.translucent()
                        ? RenderType.entityTranslucent(tex)
                        : RenderType.entityCutout(tex);
            }

            if (COVER.equals(bone.getName()) || CORE.equals(bone.getName())) {
                return RenderType.entityTranslucentCull(appearance.bodyTexture());
            }
        }

        return switch (bone.getName()) {
            case COVER -> RenderType.entityTranslucentCull(this.baseTexture);
            case FACE -> RenderType.entityTranslucent(boneTexture != null ? boneTexture : TEX_NORMAL);
            default -> null;
        };
    }

    @Override
    protected @Nullable ResourceLocation getTextureForBone(@NotNull GeoBone bone, T animatable) {
        boolean isLargo = animatable.isLargo();
        boolean useNewRender = !animatable.slimeType().legacyRender() || isLargo;

        if (useNewRender) {
            SlimeAppearanceManager.ResolvedAppearance appearance =
                    SlimeAppearanceManager.get().getAppearance(animatable.getGenetics());

            SlimeAppearanceManager.BoneFeatureData featData = findFeatureData(bone, appearance);
            if (featData != null) {
                return featData.texture();
            }

            if (COVER.equals(bone.getName()) || CORE.equals(bone.getName())) {
                return appearance.bodyTexture();
            }
        }

        if (FACE.equals(bone.getName())) {
            var type = animatable.slimeType();
            var face = faceOf(animatable);
            if (type.isUseUnion() != SlimeType.UnionFaceType.ONE) {
                if (this.customMoods != null && type.moods().containsKey(face.getTextureName()))
                    return this.customMoods;
                if (this.customMoods != null && type.isAllCustomMood())
                    return this.customMoods;
                return DEFAULT_MOODS;
            }
            return this.moods.getOrDefault(face, TEX_NORMAL);
        }

        return null;
    }

    @Override
    protected int getColourForBone(@NotNull GeoBone bone, T animatable) {
        if (animatable.slimeType().legacyRender() && !animatable.isLargo()) {
            if (FACE.equals(bone.getName())) return this.tint;
            return 0xFFFFFFFF;
        }

        var appearance = SlimeAppearanceManager.get().getAppearance(animatable.getGenetics());
        var featData = findFeatureData(bone, appearance);

        if (featData != null) {
            return featData.tinted() ? appearance.bodyTint() : 0xFFFFFFFF;
        }

        return 0xFFFFFFFF;
    }

    @Override
    protected @Nullable UvRect getUvRectForBone(@NotNull GeoBone bone, T animatable, @Nullable ResourceLocation texture) {
        if (FACE.equals(bone.getName())) {
            if (animatable.slimeType().isUseUnion() != SlimeType.UnionFaceType.ONE) {
                return faceOf(animatable).getUvRect();
            }
            return fullTexture(texture != null ? texture : TEX_NORMAL);
        }
        return null;
    }
}