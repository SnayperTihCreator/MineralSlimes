
package snaypertihcreator.mineralslimes.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import org.jetbrains.annotations.NotNull;

public final class AnimatedTextureBlender {

    private static final int FACE_X_MIN = 40;
    private static final int FACE_X_MAX = 53;
    private static final int FACE_Y_MAX = 12;

    private final ResourceLocation textureLocation;
    private final AnimatedDirectTexture dominant;
    private final AnimatedDirectTexture recessive;

    private DynamicTexture texture;
    private NativeImage output;

    private int width;
    private int height;

    public AnimatedTextureBlender(@NotNull ResourceLocation textureLocation, @NotNull AnimatedDirectTexture dominant, @NotNull AnimatedDirectTexture recessive) {
        this.textureLocation = textureLocation;
        this.dominant = dominant;
        this.recessive = recessive;
    }

    public @NotNull ResourceLocation getTextureLocation() {
        return textureLocation;
    }

    public void update() {
        TextureAnimation dom = dominant.sample();
        TextureAnimation rec = recessive.sample();

        if (dom == null || rec == null) return;

        int newWidth = Math.min(dom.getWidth(), rec.getWidth());
        int newHeight = Math.min(dom.getHeight(), rec.getHeight());

        if (newWidth <= 0 || newHeight <= 0) return;

        if (output == null || width != newWidth || height != newHeight) {
            if (texture != null) {
                Minecraft.getInstance().getTextureManager().release(textureLocation);
                texture = null;
                output = null;
            }

            width = newWidth;
            height = newHeight;

            output = new NativeImage(width, height, false);
            texture = new DynamicTexture(output);

            Minecraft.getInstance().getTextureManager().register(textureLocation, texture);
        }

        blend(dom, rec);

        texture.upload();
    }

    private void blend(TextureAnimation dom, TextureAnimation rec) {
        long totalLum = 0;
        int pixelCount = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (isFacePixel(x, y)) continue;

                int pixel = rec.getPixelRGBA(x, y);

                if (FastColor.ABGR32.alpha(pixel) <= 10) continue;

                int r = FastColor.ABGR32.red(pixel);
                int g = FastColor.ABGR32.green(pixel);
                int b = FastColor.ABGR32.blue(pixel);

                totalLum += (r * 299L + g * 587L + b * 114L) / 1000L;
                pixelCount++;
            }
        }

        float avgRecessiveLum = pixelCount > 0 ? (float) totalLum / pixelCount : 128.0F;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pDom = dom.getPixelRGBA(x, y);

                if (isFacePixel(x, y)) {
                    output.setPixelRGBA(x, y, pDom);
                    continue;
                }

                int pRec = rec.getPixelRGBA(x, y);

                int aDom = FastColor.ABGR32.alpha(pDom);
                int aRec = FastColor.ABGR32.alpha(pRec);

                if (aDom == 0 && aRec == 0) {
                    output.setPixelRGBA(x, y, 0);
                    continue;
                }

                if (aDom == 0) {
                    output.setPixelRGBA(x, y, pRec);
                    continue;
                }

                if (aRec == 0) {
                    output.setPixelRGBA(x, y, pDom);
                    continue;
                }

                int rDom = FastColor.ABGR32.red(pDom);
                int gDom = FastColor.ABGR32.green(pDom);
                int bDom = FastColor.ABGR32.blue(pDom);

                int rRec = FastColor.ABGR32.red(pRec);
                int gRec = FastColor.ABGR32.green(pRec);
                int bRec = FastColor.ABGR32.blue(pRec);

                float recLum = (rRec * 299F + gRec * 587F + bRec * 114F) / 1000F;
                float shadowFactor = recLum / avgRecessiveLum;

                float factor = Math.min(1.0F, shadowFactor);

                int rOut = Math.min(255, (int) (rDom * factor));
                int gOut = Math.min(255, (int) (gDom * factor));
                int bOut = Math.min(255, (int) (bDom * factor));

                output.setPixelRGBA(x, y, FastColor.ABGR32.color(aDom, bOut, gOut, rOut));
            }
        }
    }

    private static boolean isFacePixel(int x, int y) {
        return x >= FACE_X_MIN && x <= FACE_X_MAX && y <= FACE_Y_MAX;
    }

    public void close() {
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(textureLocation);
            texture = null;
            output = null;
        }

        width = 0;
        height = 0;
    }
}
