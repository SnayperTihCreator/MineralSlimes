package snaypertihcreator.mineralslimes.client.appearance;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.client.models.GeoModelStitcher;
import snaypertihcreator.mineralslimes.client.texture.AnimatedTextureManager;
import snaypertihcreator.mineralslimes.client.texture.SlimeTextureBlender;
import snaypertihcreator.mineralslimes.common.appearance.feature.FeatureKind;
import snaypertihcreator.mineralslimes.common.appearance.feature.SlimeFeature;
import snaypertihcreator.mineralslimes.common.appearance.feature.SlimeFeatureRegistry;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.slime.SlimeGenetics;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class SlimeAppearanceManager {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final SlimeAppearanceManager INSTANCE = new SlimeAppearanceManager();

    private static final ResourceLocation BASE_BODY_MODEL =
            MineralSlimes.modLoc("geo/entity/slime_base.geo.json");

    private final Map<SlimeGenetics, ResolvedAppearance> cache = new ConcurrentHashMap<>();

    public record BoneFeatureData(ResourceLocation texture, boolean translucent, boolean tinted) {}

    public record ResolvedAppearance(
            ResourceLocation modelLocation,
            BakedGeoModel model,
            ResourceLocation bodyTexture,
            int bodyTint,
            Map<String, BoneFeatureData> boneOverrides
    ) {}

    private SlimeAppearanceManager() {}

    public static SlimeAppearanceManager get() {
        return INSTANCE;
    }

    public void clearCache() {
        this.cache.clear();
    }

    public @NotNull ResourceLocation getDynamicModelLocation(@NotNull SlimeGenetics genetics) {
        String path = genetics.isLargo()
                ? "dynamic_geo/largo_" + genetics.primary().getPath() + "_" + Objects.requireNonNull(genetics.secondary()).getPath()
                : "dynamic_geo/" + genetics.primary().getPath();
        return MineralSlimes.modLoc(path);
    }

    @NotNull
    public ResolvedAppearance getAppearance(@NotNull SlimeGenetics genetics) {
        return this.cache.computeIfAbsent(genetics, this::buildAppearance);
    }

    @Contract("_ -> new")
    private @NotNull ResolvedAppearance buildAppearance(@NotNull SlimeGenetics genetics) {
        SlimeType primary = ModSlimes.find(genetics.primary())
                .map(ModSlimes.Entry::slimeType)
                .orElseThrow(() -> new IllegalStateException("Unknown primary slime type: " + genetics.primary()));

        SlimeType secondary = genetics.secondary() != null
                ? ModSlimes.find(genetics.secondary()).map(ModSlimes.Entry::slimeType).orElse(null)
                : null;

        boolean isLargo = secondary != null && !genetics.primary().equals(genetics.secondary());
        SlimeType dominant = primary;
        SlimeType recessive = secondary;

        if (isLargo) {
            if (recessive.priority() >= 0 && (dominant.priority() < 0 || recessive.priority() < dominant.priority())) {
                dominant = secondary;
                recessive = primary;
            }
        }

        BakedGeoModel baseGeoModel = GeckoLibCache.getBakedModels().get(BASE_BODY_MODEL);
        if (baseGeoModel == null) {
            LOGGER.error("Base slime model [{}] not found in GeckoLibCache! Verify asset path.", BASE_BODY_MODEL);
            throw new IllegalStateException("Base slime model not found: " + BASE_BODY_MODEL);
        }

        List<SlimeFeature> activeFeatures = resolveFeatures(dominant, isLargo ? recessive : null);
        BakedGeoModel stitched = GeoModelStitcher.stitchFeatures(baseGeoModel, activeFeatures);

        ResourceLocation dynamicModelLoc = getDynamicModelLocation(genetics);
        GeckoLibCache.getBakedModels().put(dynamicModelLoc, stitched);

        Map<String, BoneFeatureData> overrides = new HashMap<>();
        for (SlimeFeature feature : activeFeatures) {
            BoneFeatureData data = new BoneFeatureData(feature.texture(), feature.translucent(), feature.tinted());
            for (String boneName : feature.boneNames()) {
                overrides.put(boneName, data);
            }
        }

        String modelName = isLargo
                ? "largo_" + dominant.id().getPath() + "_" + recessive.id().getPath()
                : dominant.id().getPath();
        DiskModelCache.saveModelAsync(stitched, modelName);

        ResourceLocation bodyTex = isLargo ? AnimatedTextureManager.getOrCreateBlendedTexture(dominant, recessive)
                : SlimeTextureBlender.getTextureLocation(dominant);
        int bodyTint = dominant.tint();

        return new ResolvedAppearance(dynamicModelLoc, stitched, bodyTex, bodyTint, Collections.unmodifiableMap(overrides));
    }

    private @NotNull List<SlimeFeature> resolveFeatures(@NotNull SlimeType dominant, @Nullable SlimeType recessive) {
        List<SlimeFeature> dominantFeatures = SlimeFeatureRegistry.getFeaturesFor(dominant.id());
        if (recessive == null || dominant.priority() < 0) return dominantFeatures;

        List<SlimeFeature> recessiveFeatures = SlimeFeatureRegistry.getFeaturesFor(recessive.id());

        Map<FeatureKind, SlimeFeature> dominantByKind = new EnumMap<>(FeatureKind.class);
        for (SlimeFeature f : dominantFeatures) dominantByKind.put(f.kind(), f);

        Map<FeatureKind, SlimeFeature> recessiveByKind = new EnumMap<>(FeatureKind.class);
        for (SlimeFeature f : recessiveFeatures) recessiveByKind.put(f.kind(), f);

        List<SlimeFeature> result = new ArrayList<>();
        Set<FeatureKind> allKinds = new HashSet<>();
        allKinds.addAll(dominantByKind.keySet());
        allKinds.addAll(recessiveByKind.keySet());

        for (FeatureKind kind : allKinds) {
            FeatureKind.MergePolicy policy = kind.getPolicy();
            SlimeFeature domFeat = dominantByKind.get(kind);
            SlimeFeature recFeat = recessiveByKind.get(kind);

            switch (policy) {
                case KEEP_FIRST -> {
                    if (domFeat != null) result.add(domFeat);
                }
                case KEEP_SECOND -> {
                    if (recFeat != null) result.add(recFeat);
                }
                case KEEP_BOTH -> {
                    if (domFeat != null) result.add(domFeat);
                    if (recFeat != null && !recFeat.equals(domFeat)) result.add(recFeat);
                }
                case REPLACE -> {
                    if (recFeat != null) result.add(recFeat);
                    else if (domFeat != null) result.add(domFeat);
                }
            }
        }

        return result;
    }
}