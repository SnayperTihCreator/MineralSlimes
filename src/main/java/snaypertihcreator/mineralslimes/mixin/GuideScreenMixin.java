package snaypertihcreator.mineralslimes.mixin;

import guideme.Guide;
import guideme.color.ColorValue;
import guideme.document.LytRect;
import guideme.internal.screen.GuideScreen;
import guideme.render.GuiSprite;
import guideme.render.RenderContext;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import snaypertihcreator.mineralslimes.client.guide.CustomGuideUi;

@Mixin(value = GuideScreen.class, remap = false)
public abstract class GuideScreenMixin {
    @Unique
    private static final String SCALE_RENDER_ICON = "Lguideme/render/RenderContext;fillIcon(Lguideme/document/LytRect;Lguideme/render/GuiSprite;Lguideme/color/ColorValue;)V";
    @Unique
    private static final String SCALE_RENDER_RECT = "Lguideme/render/RenderContext;fillRect(Lguideme/document/LytRect;Lguideme/color/ColorValue;)V";

    @Unique
    private ResourceLocation mineralslimes$getGuideId() {
        return ((Guide)(((GuideScreen)(Object)this).getGuide())).getId();
    }

    @Redirect(method = "scaledRender", at= @At(value = "INVOKE", target = SCALE_RENDER_ICON))
    private void mineralslimes$background(RenderContext context, LytRect bounds, GuiSprite sprite, ColorValue color) {
        ResourceLocation guideId = mineralslimes$getGuideId();
        if (!CustomGuideUi.drawScreenBackground(context, bounds, guideId))
            context.fillIcon(bounds, sprite, color);
    }

    @Redirect(method = "scaledRender", at = @At(value = "INVOKE", target = SCALE_RENDER_RECT, ordinal = 0))
    private void mineralslimes$overlay(RenderContext context, LytRect bounds, ColorValue color) {
        ResourceLocation guideId = mineralslimes$getGuideId();
        if (!CustomGuideUi.drawDocumentOverlay(context, bounds, guideId))
            context.fillRect(bounds, color);
    }
}
