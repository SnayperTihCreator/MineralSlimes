package snaypertihcreator.mineralslimes.mixin.client;

import guideme.compiler.PageCompiler;
import guideme.document.block.LytBlock;
import guideme.document.block.table.LytTable;
import guideme.libs.mdast.gfm.model.GfmTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snaypertihcreator.mineralslimes.common.guide.LytTableExtension;
import snaypertihcreator.mineralslimes.common.guide.TableStyleState;

@Mixin(PageCompiler.class)
public abstract class PageCompilerMixin {
    @Inject(method = "compileTable", at = @At("RETURN"))
    private void mineralslimes$applyTableStyle(GfmTable astTable, CallbackInfoReturnable<LytBlock> cir) {
        if (cir.getReturnValue() instanceof LytTable table) {
            PageCompiler compiler = (PageCompiler)(Object)this;
            ((LytTableExtension)table).mineralslimes$setBorderless(compiler.getCompilerState(TableStyleState.BORDERLESS));
        }
    }
}
