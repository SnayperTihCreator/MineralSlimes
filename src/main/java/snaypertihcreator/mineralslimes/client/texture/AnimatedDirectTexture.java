
package snaypertihcreator.mineralslimes.client.texture;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class AnimatedDirectTexture extends AbstractTexture {

    private static final int GL_TEXTURE_2D = 3553;
    private static final int GL_TEXTURE_WRAP_S = 10242;
    private static final int GL_TEXTURE_WRAP_T = 10243;
    private static final int GL_TEXTURE_MIN_FILTER = 10241;
    private static final int GL_TEXTURE_MAG_FILTER = 10240;
    private static final int GL_REPEAT = 10497;
    private static final int GL_CLAMP_TO_EDGE = 33071;
    private static final int GL_NEAREST = 9728;
    private static final int GL_LINEAR = 9729;

    private final ResourceLocation location;

    private NativeImage[] frames;
    private int[] frameTimes;

    private int frameWidth;
    private int frameHeight;

    private int currentFrame;
    private int tickCounter;

    private boolean animated;
    private boolean blur;
    private boolean clamp;
    private boolean interpolate;
    private boolean closed;

    private NativeImage scratch;

    public AnimatedDirectTexture(ResourceLocation location) {
        this.location = location;
    }

    @SuppressWarnings("resource")
    @Override
    public void load(ResourceManager rm) throws IOException {
        Resource resource = rm.getResourceOrThrow(location);

        TextureMetadataSection tm = resource.metadata().getSection(TextureMetadataSection.SERIALIZER).orElse(null);

        boolean newBlur = tm != null && tm.isBlur();
        boolean newClamp = tm != null && tm.isClamp();

        AnimationMetadataSection am = resource.metadata().getSection(AnimationMetadataSection.SERIALIZER).orElse(null);

        boolean hasAnim = am != null && am != AnimationMetadataSection.EMPTY;
        boolean newInterpolate = hasAnim && am.isInterpolatedFrames();

        NativeImage[] newFrames = null;
        int[] newTimes;
        int newFrameWidth;
        int newFrameHeight;
        boolean newAnimated;

        try (InputStream is = resource.open();
             NativeImage full = NativeImage.read(is)) {

            int imgW = full.getWidth();
            int imgH = full.getHeight();

            if (hasAnim) {
                var size = am.calculateFrameSize(imgW, imgH);
                newFrameWidth = size.width();
                newFrameHeight = size.height();
            } else {
                newFrameWidth = imgW;
                newFrameHeight = imgH;
            }

            if (newFrameWidth <= 0 || newFrameHeight <= 0
                    || imgW % newFrameWidth != 0
                    || imgH % newFrameHeight != 0) {
                throw new IOException("Invalid animation frame dimensions: " + location);
            }

            int cols = imgW / newFrameWidth;
            int rows = imgH / newFrameHeight;
            int totalCells = cols * rows;

            List<Integer> indices = new ArrayList<>();
            List<Integer> times = new ArrayList<>();

            if (hasAnim) {
                am.forEachFrame((index, time) -> {
                    if (index < 0 || index >= totalCells)
                        throw new IllegalArgumentException("Invalid animation frame index " + index + " in " + location);

                    int duration = time > 0 ? time : am.getDefaultFrameTime();
                    indices.add(index);
                    times.add(Math.max(1, duration));
                });
            }

            if (indices.isEmpty()) {
                int defaultTime = hasAnim ? am.getDefaultFrameTime() : 1;
                defaultTime = Math.max(1, defaultTime);

                for (int i = 0; i < totalCells; i++) {
                    indices.add(i);
                    times.add(defaultTime);
                }
            }

            newAnimated = indices.size() > 1;

            int count = indices.size();

            newFrames = new NativeImage[count];
            newTimes = new int[count];

            for (int i = 0; i < count; i++) {
                int idx = indices.get(i);

                int col = idx % cols;
                int row = idx / cols;

                newTimes[i] = times.get(i);
                newFrames[i] = new NativeImage(newFrameWidth, newFrameHeight, false);

                full.copyRect(newFrames[i], col * newFrameWidth, row * newFrameHeight, 0, 0, newFrameWidth, newFrameHeight, false, false);
            }

        } catch (Throwable t) {
            closeFrames(newFrames);
            switch (t) {
                case IOException e -> throw e;
                case RuntimeException e -> throw e;
                case Error e -> throw e;
                default -> {}
            }

            throw new IOException("Failed to load animated texture: " + location, t);
        }

        closeFrames(frames);

        if (scratch != null) {
            scratch.close();
            scratch = null;
        }

        frames = newFrames;
        frameTimes = newTimes;

        frameWidth = newFrameWidth;
        frameHeight = newFrameHeight;

        animated = newAnimated;
        blur = newBlur;
        clamp = newClamp;
        interpolate = newInterpolate;

        currentFrame = 0;
        tickCounter = 0;
        closed = false;

        TextureUtil.prepareImage(getId(), 0, frameWidth, frameHeight);

        GlStateManager._bindTexture(getId());
        GlStateManager._texParameter(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, clamp ? GL_CLAMP_TO_EDGE : GL_REPEAT);
        GlStateManager._texParameter(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, clamp ? GL_CLAMP_TO_EDGE : GL_REPEAT);
        GlStateManager._texParameter(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, blur ? GL_LINEAR : GL_NEAREST);
        GlStateManager._texParameter(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, blur ? GL_LINEAR : GL_NEAREST);

        uploadFrame(0);
    }

    private static void closeFrames(@Nullable NativeImage[] images) {
        if (images == null) return;
        for (NativeImage image : images) if (image != null) image.close();
    }

    private void uploadFrame(int index) {
        GlStateManager._bindTexture(getId());

        NativeImage frame = frames[index];
        frame.upload(0, 0, 0, 0, 0, frameWidth, frameHeight, blur, clamp);
    }

    public void tick() {
        if (closed || frames == null || !animated) return;

        tickCounter++;

        int duration = frameTimes[currentFrame];

        if (tickCounter >= duration) {
            tickCounter = 0;
            currentFrame = (currentFrame + 1) % frames.length;
            uploadFrame(currentFrame);
            return;
        }

        if (interpolate && duration > 1) {
            int next = (currentFrame + 1) % frames.length;
            uploadBlended(currentFrame, next, (float) tickCounter / duration);
        }
    }

    private void uploadBlended(int cur, int next, float t) {
        if (scratch == null || scratch.getWidth() != frameWidth || scratch.getHeight() != frameHeight) {
            if (scratch != null) scratch.close();
            scratch = new NativeImage(frameWidth, frameHeight, false);
        }

        NativeImage a = frames[cur];
        NativeImage b = frames[next];

        for (int y = 0; y < frameHeight; y++) {
            for (int x = 0; x < frameWidth; x++)
                scratch.setPixelRGBA(x, y, lerpPixel(a.getPixelRGBA(x, y), b.getPixelRGBA(x, y), t));
        }

        GlStateManager._bindTexture(getId());
        scratch.upload(0, 0, 0, 0, 0, frameWidth, frameHeight, blur, clamp);
    }

    @Nullable
    public TextureAnimation sample() {
        if (closed || frames == null || frames.length == 0) return null;

        int next = (currentFrame + 1) % frames.length;

        float progress = interpolate && animated ? (float) tickCounter / frameTimes[currentFrame] : 0.0F;

        return new TextureAnimation(frames[currentFrame], frames[next], progress);
    }

    private static int lerpPixel(int a, int b, float t) {
        return FastColor.ABGR32.color(
                Mth.lerpInt(t, FastColor.ABGR32.alpha(a), FastColor.ABGR32.alpha(b)),
                Mth.lerpInt(t, FastColor.ABGR32.blue(a), FastColor.ABGR32.blue(b)),
                Mth.lerpInt(t, FastColor.ABGR32.green(a), FastColor.ABGR32.green(b)),
                Mth.lerpInt(t, FastColor.ABGR32.red(a), FastColor.ABGR32.red(b))
        );
    }

    @Override
    public void close() {
        if (closed) return;

        closed = true;

        if (scratch != null) {
            scratch.close();
            scratch = null;
        }

        closeFrames(frames);

        frames = null;
        frameTimes = null;

        currentFrame = 0;
        tickCounter = 0;

        releaseId();
    }
}
