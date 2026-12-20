package snaypertihcreator.mineralslimes.common.appearance.feature;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public enum FeatureKind implements StringRepresentable {
    BODY("body", "cover", MergePolicy.KEEP_FIRST),
    EARS("ears", "cover", MergePolicy.REPLACE),
    TAIL("tail", "cover", MergePolicy.REPLACE),
    WINGS("wings", "cover", MergePolicy.KEEP_FIRST),
    SPIKES("spikes", "cover", MergePolicy.KEEP_BOTH),
    CRYSTALS("crystals", "cover", MergePolicy.KEEP_BOTH);

    public enum MergePolicy { KEEP_FIRST, KEEP_SECOND, KEEP_BOTH, REPLACE }

    private final String name;
    private final String defaultTargetBone;
    private final MergePolicy policy;

    FeatureKind(String name, String defaultTargetBone, MergePolicy policy) {
        this.name = name;
        this.defaultTargetBone = defaultTargetBone;
        this.policy = policy;
    }

    @Override
    public @NotNull String getSerializedName() { return this.name; }
    public String getDefaultTargetBone() { return this.defaultTargetBone; }
    public MergePolicy getPolicy() { return this.policy; }


}
