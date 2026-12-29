package snaypertihcreator.mineralslimes.mixin;

import guideme.navigation.NavigationNode;
import net.minecraft.locale.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NavigationNode.class, remap = false)
public class NavigationNodeMixin {

    @Inject(method = "title", at = @At("RETURN"), cancellable = true)
    private void mineralslimes$translateNavigationTitle(CallbackInfoReturnable<String> cir) {
        String original = cir.getReturnValue();
        if (original != null && Language.getInstance().has(original)) {
            cir.setReturnValue(Language.getInstance().getOrDefault(original));
        }
    }
}