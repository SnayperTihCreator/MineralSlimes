package snaypertihcreator.mineralslimes.client.guide;

import guideme.document.LytRect;
import guideme.render.RenderContext;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

public final class CustomGuideUi {
    private CustomGuideUi() {}
    private static final Map<ResourceLocation, GuideCustomization> CUSTOMIZATIONS = new HashMap<>();

    public static void register(ResourceLocation id, GuideCustomization customization) {
        CUSTOMIZATIONS.put(id, customization);
    }

    public static GuideCustomization get(ResourceLocation id) {
        return CUSTOMIZATIONS.get(id);
    }

    public static boolean drawScreenBackground(RenderContext ctx, LytRect bounds, ResourceLocation id) {
        GuideCustomization customization = get(id);

        if (customization == null) return false;
        var overlay = customization.drawBackground(ctx, bounds);
        return overlay == GuideCustomization.Overlay.CUSTOM;

    }

    public static boolean drawDocumentOverlay(RenderContext ctx, LytRect bounds, ResourceLocation id) {
        GuideCustomization customization = get(id);
        if (customization == null) return false;
        var overlay = customization.drawOverlay(ctx, bounds);
        return overlay == GuideCustomization.Overlay.CUSTOM;
    }
}
