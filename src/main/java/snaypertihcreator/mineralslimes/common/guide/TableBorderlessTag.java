package snaypertihcreator.mineralslimes.common.guide;

import guideme.compiler.PageCompiler;
import guideme.compiler.TagCompiler;
import guideme.document.block.LytBlockContainer;
import guideme.libs.mdast.mdx.model.MdxJsxFlowElement;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Set;

public final class TableBorderlessTag implements TagCompiler {
    @Contract(value = " -> new", pure = true)
    @Override
    public @NotNull @Unmodifiable Set<String> getTagNames() {
        return Set.of("TableBorderless");
    }

    @Override
    public void compileBlockContext(PageCompiler compiler, LytBlockContainer parent, MdxJsxFlowElement el) {
        compiler.setCompilerState(TableStyleState.BORDERLESS, true);
    }
}
