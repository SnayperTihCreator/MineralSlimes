package snaypertihcreator.mineralslimes.datagen.extra.wiki;

import java.util.*;

public class MDDocument implements MDElement{
    private final Map<String, Object> frontmatter = new LinkedHashMap<>();
    private final List<MDElement> elements = new ArrayList<>();

    public MDDocument setMeta(String key, Object value) {
        this.frontmatter.put(key, value);
        return this;
    }

    public MDDocument add(MDElement element) {
        this.elements.add(element);
        return this;
    }

    @Override
    public void appendTo(StringBuilder sb) {
        if (!frontmatter.isEmpty()) {
            sb.append("---\n");
            frontmatter.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
            sb.append("---\n\n");
        }

        for (MDElement element : elements) {
            element.appendTo(sb);
        }
    }

    public String render() {
        StringBuilder sb = new StringBuilder();
        this.appendTo(sb);
        return sb.toString();
    }
}
