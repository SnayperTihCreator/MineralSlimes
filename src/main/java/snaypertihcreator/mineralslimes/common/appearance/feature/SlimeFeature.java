package snaypertihcreator.mineralslimes.common.appearance.feature;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

public record SlimeFeature(
        ResourceLocation id, FeatureKind kind,
        ResourceLocation model, ResourceLocation texture,
        String socket, List<String> boneNames,
        boolean translucent, boolean tinted
) {
    @Contract("_, _ -> new")
    public static @NotNull Builder builder(ResourceLocation id, FeatureKind kind) {
        return new Builder(id, kind);
    }

    public static class Builder {
        private final ResourceLocation id;
        private final FeatureKind kind;

        private ResourceLocation model;
        private ResourceLocation texture;
        private String socket = "cover";
        private List<String> boneNames = List.of();
        private boolean translucent = false;
        private boolean tinted = false;

        public Builder(ResourceLocation id, FeatureKind kind) {
            this.id = id;
            this.kind = kind;
        }

        public Builder model(ResourceLocation model) {
            this.model = model;
            return this;
        }

        public Builder texture(ResourceLocation texture) {
            this.texture = texture;
            return this;
        }

        public Builder socket(String socket) {
            this.socket = socket;
            return this;
        }

        public Builder bones(String... bones) {
            this.boneNames = List.of(bones);
            return this;
        }

        public Builder translucent(boolean translucent) {
            this.translucent = translucent;
            return this;
        }

        public Builder tinted(boolean tinted) {
            this.tinted = tinted;
            return this;
        }

        public Builder tinted(){
            this.tinted = true;
            return this;
        }

        public SlimeFeature build() {
            Objects.requireNonNull(model, "Feature model cannot be null");
            Objects.requireNonNull(texture, "Feature texture cannot be null");
            return new SlimeFeature(id, kind, model, texture, socket, boneNames, translucent, tinted);
        }
    }
}
