package snaypertihcreator.mineralslimes.common.appearance.feature;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;
import snaypertihcreator.mineralslimes.MineralSlimes;

import java.util.*;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

public final class SlimeFeatureRegistry {
    private SlimeFeatureRegistry() {}

    private static final Map<ResourceLocation, List<SlimeFeature>> SLIME_FEATURES = new HashMap<>();

    public static void register(ResourceLocation slimeId, SlimeFeature... features) {
        SLIME_FEATURES.computeIfAbsent(slimeId, k -> new ArrayList<>()).addAll(Arrays.asList(features));
    }

    @NotNull @Unmodifiable
    public static  List<SlimeFeature> getFeaturesFor(ResourceLocation slimeId) {
        return List.copyOf(SLIME_FEATURES.getOrDefault(slimeId, List.of()));
    }

    @SuppressWarnings("SameParameterValue")
    @Contract("_ -> new")
    private static @NotNull ResourceLocation model(String name) {
        return modLoc("geo/features/%s.geo.json".formatted(name));
    }

    @SuppressWarnings("SameParameterValue")
    @Contract("_ -> new")
    private static @NotNull ResourceLocation texture(String name) {
        return modLoc("textures/features/%s.png".formatted(name));
    }

    public static final SlimeFeature ROCKY_SPIKES = SlimeFeature.builder(modLoc("rocky_spikes"), FeatureKind.SPIKES)
            .model(model("rocky_spikes")).texture(texture("rocky_features")).socket("cover").bones("spikes")
            .build();
    public static final SlimeFeature TUBBY_EARS = SlimeFeature.builder(modLoc("tubby_ears"), FeatureKind.EARS)
            .model(model("tubby_ears")).texture(texture("tubby_features")).socket("cover").bones("ears").tinted()
            .build();
    public static final SlimeFeature TUBBY_TAIL = SlimeFeature.builder(modLoc("tubby_tail"), FeatureKind.TAIL)
            .model(model("tubby_tail")).texture(texture("tubby_features")).socket("cover").bones("tail").tinted()
            .build();

    static {
        register(MineralSlimes.modLoc("rocky"), ROCKY_SPIKES);
        register(MineralSlimes.modLoc("tubby"), TUBBY_EARS,  TUBBY_TAIL);
    }
}
