package snaypertihcreator.mineralslimes.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public record TextureAnimation(@NotNull NativeImage current, @NotNull NativeImage next, float progress) {
    public int getWidth() {
        return current.getWidth();
    }

    public int getHeight() {
        return current.getHeight();
    }

    public int getPixelRGBA(int x, int y) {
        if (progress <= 0.0F) return current.getPixelRGBA(x, y);
        if (progress >= 1.0F) return next.getPixelRGBA(x, y);

        int a = current.getPixelRGBA(x, y);
        int b = next.getPixelRGBA(x, y);

        return FastColor.ABGR32.color(
                Mth.lerpInt(progress, FastColor.ABGR32.alpha(a), FastColor.ABGR32.alpha(b)),
                Mth.lerpInt(progress, FastColor.ABGR32.blue(a), FastColor.ABGR32.blue(b)),
                Mth.lerpInt(progress, FastColor.ABGR32.green(a), FastColor.ABGR32.green(b)),
                Mth.lerpInt(progress, FastColor.ABGR32.red(a), FastColor.ABGR32.red(b))
        );
    }
}