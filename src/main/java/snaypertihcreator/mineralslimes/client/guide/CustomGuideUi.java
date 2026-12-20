package snaypertihcreator.mineralslimes.client.guide;

import guideme.color.ConstantColor;
import guideme.document.LytRect;
import guideme.render.RenderContext;
import org.jetbrains.annotations.NotNull;

public class CustomGuideUi {
    private static final int DOCUMENT_OVERLAY = 0x40202028;

    private CustomGuideUi() {}

    public static void drawScreenBackground(@NotNull RenderContext context, LytRect rect) {
        context.fillRect(rect, new ConstantColor(0xFF01df45));
    }

    public static int documentOverlayColor() {
        return DOCUMENT_OVERLAY;
    }


}
