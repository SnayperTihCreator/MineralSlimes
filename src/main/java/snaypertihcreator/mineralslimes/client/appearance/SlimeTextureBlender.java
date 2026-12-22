package snaypertihcreator.mineralslimes.client.appearance;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FastColor;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class SlimeTextureBlender {
    private static final Map<String, ResourceLocation> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final Path CACHE_DIR = Path.of(".cache", MineralSlimes.MODID, "blended_textures");

    private SlimeTextureBlender() {}

    public static @NotNull ResourceLocation getTextureLocation(@NotNull SlimeType type) {
        return MineralSlimes.modLoc("textures/entity/slime/" + type.modelKey() + ".png");
    }

    public static @NotNull ResourceLocation getOrCreateBlendedTexture(@NotNull SlimeType dominant, @NotNull SlimeType recessive) {
        String cacheKey = "largo_" + dominant.id().getPath() + "_" + recessive.id().getPath();
        return TEXTURE_CACHE.computeIfAbsent(cacheKey, k -> createBlendedTexture(dominant, recessive, cacheKey));
    }

    private static ResourceLocation createBlendedTexture(SlimeType dominant, SlimeType recessive, String cacheKey) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation dominantLoc = getTextureLocation(dominant);
        ResourceLocation recessiveLoc = getTextureLocation(recessive);

        try {
            Optional<Resource> res1 = mc.getResourceManager().getResource(dominantLoc);
            Optional<Resource> res2 = mc.getResourceManager().getResource(recessiveLoc);

            if (res1.isEmpty() || res2.isEmpty()) {
                MineralSlimes.LOGGER.warn("Not loaded for blend: {} or {}", dominantLoc, recessiveLoc);
                return dominantLoc;
            }

            try (InputStream is1 = res1.get().open();
                 InputStream is2 = res2.get().open();
                 NativeImage imgDominant = NativeImage.read(is1);
                 NativeImage imgRecessive = NativeImage.read(is2)) {

                int width = Math.min(imgDominant.getWidth(), imgRecessive.getWidth());
                int height = Math.min(imgDominant.getHeight(), imgRecessive.getHeight());
                NativeImage blended = new NativeImage(width, height, false);

                long totalLum = 0;
                int pixelCount = 0;
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        if (x >= 40 && x <= 53 && y <= 12) continue;
                        int p = imgRecessive.getPixelRGBA(x, y);
                        if (FastColor.ABGR32.alpha(p) > 10) {
                            int r = FastColor.ABGR32.red(p);
                            int g = FastColor.ABGR32.green(p);
                            int b = FastColor.ABGR32.blue(p);
                            totalLum += (r * 299L + g * 587L + b * 114L) / 1000L;
                            pixelCount++;
                        }
                    }
                }
                float avgRecessiveLum = pixelCount > 0 ? (float) totalLum / pixelCount : 128f;

                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        if (x >= 40 && x <= 53 && y <= 12) {
                            blended.setPixelRGBA(x, y, imgDominant.getPixelRGBA(x, y));
                            continue;
                        }

                        int pDom = imgDominant.getPixelRGBA(x, y);
                        int pRec = imgRecessive.getPixelRGBA(x, y);

                        int aDom = FastColor.ABGR32.alpha(pDom);
                        int aRec = FastColor.ABGR32.alpha(pRec);

                        if (aDom == 0 && aRec == 0) {
                            blended.setPixelRGBA(x, y, 0);
                            continue;
                        } else if (aDom == 0) {
                            blended.setPixelRGBA(x, y, pRec);
                            continue;
                        } else if (aRec == 0) {
                            blended.setPixelRGBA(x, y, pDom);
                            continue;
                        }

                        int rDom = FastColor.ABGR32.red(pDom);
                        int gDom = FastColor.ABGR32.green(pDom);
                        int bDom = FastColor.ABGR32.blue(pDom);

                        int rRec = FastColor.ABGR32.red(pRec);
                        int gRec = FastColor.ABGR32.green(pRec);
                        int bRec = FastColor.ABGR32.blue(pRec);

                        float recLum = (rRec * 299f + gRec * 587f + bRec * 114f) / 1000f;

                        float shadowFactor = recLum / avgRecessiveLum;

                        int rOut = Math.min(255, (int) (rDom * Math.min(1.0f, shadowFactor)));
                        int gOut = Math.min(255, (int) (gDom * Math.min(1.0f, shadowFactor)));
                        int bOut = Math.min(255, (int) (bDom * Math.min(1.0f, shadowFactor)));

                        blended.setPixelRGBA(x, y, FastColor.ABGR32.color(aDom, bOut, gOut, rOut));
                    }
                }

                ResourceLocation dynamicLoc = MineralSlimes.modLoc("dynamic_texture/" + cacheKey);
                DynamicTexture dynamicTexture = new DynamicTexture(blended);
                mc.getTextureManager().register(dynamicLoc, dynamicTexture);

                saveToDisk(blended, cacheKey + ".png");
                MineralSlimes.LOGGER.info("Loaded {} x {} for {}", blended.getWidth(), blended.getHeight(), cacheKey);
                return dynamicLoc;
            }
        } catch (IOException e) {
            MineralSlimes.LOGGER.error("[MineralSlimes] Error loading dynamic texture image!", e);
            return dominantLoc;
        }
    }

    private static void saveToDisk(NativeImage image, String fileName) {
        try {
            Files.createDirectories(CACHE_DIR);
            File file = CACHE_DIR.resolve(fileName).toFile();
            image.writeToFile(file);
        } catch (Exception ignored) {
        }
    }
}