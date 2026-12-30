package snaypertihcreator.mineralslimes.mixin.client;

import guideme.color.ColorValue;
import guideme.document.block.table.LytTable;
import guideme.render.RenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import snaypertihcreator.mineralslimes.common.guide.LytTableExtension;

@Mixin(LytTable.class)
public abstract class LytTableRenderMixin {
    @Unique
    private static final String RENDER_RECT = "Lguideme/render/RenderContext;fillRect(IIIILguideme/color/ColorValue;)V";


    @Redirect(method = "render", at = @At(value = "INVOKE", target = RENDER_RECT, ordinal = 0))
    private void mineralslimes$hideVerticalBorders(RenderContext context, int x, int y, int width, int height, ColorValue color) {
        if (!((LytTableExtension)this).mineralslimes$isBorderless())
            context.fillRect(x, y, width, height, color);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = RENDER_RECT, ordinal = 1))
    private void mineralslimes$hideHorizontalBorders(RenderContext context, int x, int y, int width, int height, ColorValue color) {
        if (!((LytTableExtension)this).mineralslimes$isBorderless())
            context.fillRect(x, y, width, height, color);
    }
}
