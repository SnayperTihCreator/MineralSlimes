package snaypertihcreator.mineralslimes.client.models;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.appearance.feature.SlimeFeature;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.ArrayList;
import java.util.List;

public class GeoModelStitcher {
    public static @NotNull BakedGeoModel stitchFeatures(@NotNull BakedGeoModel baseModel, List<SlimeFeature> features) {
        List<GeoBone> clonedRoots = new ArrayList<>();
        for (GeoBone root : baseModel.topLevelBones())
            clonedRoots.add(deepCopyBone(root, null));

        BakedGeoModel compositeModel = new BakedGeoModel(clonedRoots, baseModel.properties());

        for (SlimeFeature feature : features) {
            BakedGeoModel featureModel = GeckoLibCache.getBakedModels().get(feature.model());
            if (featureModel == null) continue;
            GeoBone socketBone = compositeModel.getBone(feature.socket()).orElse(null);
            if (socketBone == null) continue;

            for (GeoBone featureRoot : featureModel.topLevelBones())
                socketBone.getChildBones().add(deepCopyBone(featureRoot, socketBone));

        }

        return compositeModel;
    }

    public static @NotNull BakedGeoModel stitch(@NotNull BakedGeoModel baseModel, List<BakedGeoModel> featureModels, String targetSocket) {
        List<GeoBone> clonedRoots = new ArrayList<>();
        for (GeoBone root : baseModel.topLevelBones()) clonedRoots.add(deepCopyBone(root, null));

        BakedGeoModel compositeModel = new BakedGeoModel(clonedRoots, baseModel.properties());

        GeoBone socketBone = compositeModel.getBone(targetSocket).orElse(null);
        if (socketBone == null) return compositeModel;

        for (BakedGeoModel featureModel : featureModels) {
            for (GeoBone featureRoot : featureModel.topLevelBones()) {
                if (featureRoot.getName().equalsIgnoreCase(targetSocket)) {
                    for (GeoBone child : featureRoot.getChildBones())
                        socketBone.getChildBones().add(deepCopyBone(child, socketBone));
                } else socketBone.getChildBones().add(deepCopyBone(featureRoot, socketBone));
            }
        }

        return compositeModel;
    }

    private static @NotNull GeoBone deepCopyBone(@NotNull GeoBone source, @Nullable GeoBone newParent) {
        GeoBone copy = new GeoBone(
                newParent,
                source.getName(),
                source.getMirror(),
                source.getInflate(),
                source.shouldNeverRender(),
                source.getReset()
        );

        copy.updateRotation(source.getRotX(), source.getRotY(), source.getRotZ());
        copy.updatePosition(source.getPosX(), source.getPosY(), source.getPosZ());
        copy.updateScale(source.getScaleX(), source.getScaleY(), source.getScaleZ());
        copy.updatePivot(source.getPivotX(), source.getPivotY(), source.getPivotZ());

        copy.getCubes().addAll(source.getCubes());

        for (GeoBone child : source.getChildBones())
            copy.getChildBones().add(deepCopyBone(child, copy));

        copy.saveInitialSnapshot();

        return copy;
    }
}