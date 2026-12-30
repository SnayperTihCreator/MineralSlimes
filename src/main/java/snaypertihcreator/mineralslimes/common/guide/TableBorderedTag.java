package snaypertihcreator.mineralslimes.common.guide;

import guideme.compiler.PageCompiler;
import guideme.compiler.TagCompiler;
import guideme.document.block.LytBlockContainer;
import guideme.libs.mdast.mdx.model.MdxJsxFlowElement;

import java.util.Set;

public final class TableBorderedTag implements TagCompiler {
    @Override
    public Set<String> getTagNames() {
        return Set.of("TableBordered");
    }

    @Override
    public void compileBlockContext(PageCompiler compiler, LytBlockContainer parent, MdxJsxFlowElement el) {
        compiler.setCompilerState(TableStyleState.BORDERLESS, false);
    }
}
