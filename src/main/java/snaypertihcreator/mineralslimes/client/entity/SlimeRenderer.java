package snaypertihcreator.mineralslimes.client.entity;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import snaypertihcreator.mineralslimes.common.slime.FaceExpression;
import snaypertihcreator.mineralslimes.common.slime.LocomotionType;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.EnumMap;
import java.util.Map;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;
import static snaypertihcreator.mineralslimes.common.slime.FaceExpression.UvRect;

public class SlimeRenderer<T extends AbstractSlimeEntity> extends AbstractSlimeRenderer<T> {
    private static final String FACE = "face";
    private static final String COVER = "cover";

    private static final ResourceLocation TEX_NORMAL = modLoc("textures/entity/mood/normal.png");
    private static final ResourceLocation DEFAULT_MOODS = modLoc("textures/entity/mood/default.png");
    private ResourceLocation CUSTOM_MOODS = null;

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
            moods = new EnumMap<>(FaceExpression.class);
            for (FaceExpression face : FaceExpression.values()) handleCustomMood(type, face);
        }

        this.CUSTOM_MOODS = (type.isUseUnion() == SlimeType.UnionFaceType.CUSTOM)? getMood(type.id().getPath()): null;
    }

    private void handleCustomMood(@NotNull SlimeType type, @NotNull FaceExpression face) {
        String texId = type.moods().get(face.getTextureName());
        if (texId != null) moods.put(face, getMood(texId));
        else moods.put(face, getMood(face.getTextureName()));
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

    @Override
    protected @Nullable RenderType getRenderTypeForBone(@NotNull GeoBone bone, T animatable, @Nullable ResourceLocation boneTexture) {
        return switch (bone.getName()) {
            case COVER -> RenderType.entityTranslucentCull(this.baseTexture);
            case FACE -> RenderType.entityTranslucent(boneTexture != null ? boneTexture : TEX_NORMAL);
            default -> null;
        };
    }

    @Override
    protected @Nullable ResourceLocation getTextureForBone(@NotNull GeoBone bone, T animatable) {
        if (FACE.equals(bone.getName())) {
            var type = animatable.slimeType();
            var face = faceOf(animatable);
            if (type.isUseUnion() != SlimeType.UnionFaceType.ONE){
                if (CUSTOM_MOODS != null && type.moods().containsKey(face.getTextureName()) )
                    return CUSTOM_MOODS;
                if (CUSTOM_MOODS != null && type.isAllCustomMood())
                    return CUSTOM_MOODS;
                return DEFAULT_MOODS;
            }
            return moods.getOrDefault(face, TEX_NORMAL);
        }
        return null;
    }

    @Override
    protected int getColourForBone(@NotNull GeoBone bone, T animatable) {
        if (FACE.equals(bone.getName())) return tint;
        return 0xFFFFFFFF;
    }

    @Override
    protected @Nullable UvRect getUvRectForBone(@NotNull GeoBone bone, T animatable, @Nullable ResourceLocation texture) {
        if (FACE.equals(bone.getName())) {
            if (animatable.slimeType().isUseUnion() != SlimeType.UnionFaceType.ONE)
                return faceOf(animatable).getUvRect();
            return fullTexture(texture != null ? texture : TEX_NORMAL);
        }
        return null;
    }
}