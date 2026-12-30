package snaypertihcreator.mineralslimes.client.guide;

import guideme.document.LytRect;
import guideme.render.RenderContext;

public interface GuideCustomization {
    enum Overlay { DEFAULT, CUSTOM};

    default Overlay drawBackground(RenderContext ctx, LytRect bounds) {
        return Overlay.DEFAULT;
    }

    default Overlay drawOverlay(RenderContext ctx, LytRect bounds) {
        return Overlay.DEFAULT;
    }
}
