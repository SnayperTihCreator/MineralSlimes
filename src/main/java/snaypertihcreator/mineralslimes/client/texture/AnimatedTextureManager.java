
package snaypertihcreator.mineralslimes.client.texture;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(value = Dist.CLIENT, modid = MineralSlimes.MODID)
public final class AnimatedTextureManager {

    private static final Map<ResourceLocation, AnimatedDirectTexture> REGISTRY = new HashMap<>();
    private static final Map<String, AnimatedTextureBlender> BLENDERS = new HashMap<>();

    private AnimatedTextureManager() {
    }

    public static void register(@NotNull ResourceLocation location) {
        if (REGISTRY.containsKey(location)) return;

        AnimatedDirectTexture tex = new AnimatedDirectTexture(location);

        Minecraft.getInstance().getTextureManager().register(location, tex);
        REGISTRY.put(location, tex);
    }

    public static void registerAll(ResourceLocation @NotNull ... locations) {
        for (ResourceLocation loc : locations) register(loc);
    }

    @Nullable
    public static AnimatedDirectTexture getTexture(@NotNull ResourceLocation location) {
        return REGISTRY.get(location);
    }

    public static @NotNull ResourceLocation getOrCreateBlendedTexture(@NotNull SlimeType dominant, @NotNull SlimeType recessive) {
        String key = "largo_" + dominant.id().getPath() + "_" + recessive.id().getPath();

        ResourceLocation location = MineralSlimes.modLoc("dynamic_texture/" + key);

        AnimatedTextureBlender blender = BLENDERS.computeIfAbsent(key, k -> {
            ResourceLocation dominantLoc = SlimeTextureBlender.getTextureLocation(dominant);
            ResourceLocation recessiveLoc = SlimeTextureBlender.getTextureLocation(recessive);

            register(dominantLoc);
            register(recessiveLoc);

            AnimatedDirectTexture dominantTexture = getTexture(dominantLoc);
            AnimatedDirectTexture recessiveTexture = getTexture(recessiveLoc);

            if (dominantTexture == null || recessiveTexture == null)
                throw new IllegalStateException("Failed to register source textures for " + key);

            return new AnimatedTextureBlender(location, dominantTexture, recessiveTexture);
        });

        blender.update();

        return blender.getTextureLocation();
    }


    @SubscribeEvent
    public static void onClientTick(@NotNull ClientTickEvent.Post event) {
        for (AnimatedDirectTexture tex : REGISTRY.values()) tex.tick();
        for (AnimatedTextureBlender blender : BLENDERS.values()) blender.update();
    }
}
