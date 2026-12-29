package snaypertihcreator.mineralslimes.datagen.extra.wiki;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Consumer;

@SuppressWarnings("unchecked")
public class MDBuilder<SELF extends MDBuilder<SELF>> {
    protected MDDocument document = new MDDocument();

    protected SELF self() {
        return (SELF) this;
    }

    @Contract(" -> new")
    public static @NotNull MDBuilder<?> create() {
        return new MDBuilder<>();
    }

    public SELF element(MDElement element) {
        this.document.add(element);
        return self();
    }

    public SELF custom(@NotNull Consumer<StringBuilder> consumer) {
        return element(consumer::accept);
    }

    public SELF meta(String key, Object value) {
        this.document.setMeta(key, value);
        return self();
    }

    public SELF h1(String text) { return header(1, text); }
    public SELF h2(String text) { return header(2, text); }
    public SELF h3(String text) { return header(3, text); }

    public SELF header(int level, String text) {
        return element(sb -> sb.append("#".repeat(Math.max(1, level))).append(" ").append(text).append("\n\n"));
    }

    public SELF p(String text) {
        return element(sb -> sb.append(text).append("\n\n"));
    }

    public SELF hr() {
        return element(sb -> sb.append("---\n\n"));
    }

    public SELF bullet(String text) {
        return element(sb -> sb.append("* ").append(text).append("\n"));
    }

    public SELF numbered(int num, String text) {
        return element(sb -> sb.append(num).append(". ").append(text).append("\n"));
    }

    public SELF endList() {
        return element(sb -> sb.append("\n"));
    }

    public SELF blockquote(String text) {
        return element(sb -> {
            for (String line : text.split("\n")) {
                sb.append("> ").append(line).append("\n");
            }
            sb.append("\n");
        });
    }

    public SELF codeBlock(String lang, String code) {
        return element(sb -> sb.append("```").append(lang).append("\n").append(code).append("\n```\n\n"));
    }

    public SELF table(List<String> headers, List<List<String>> rows) {
        return element(sb -> {
            sb.append("| ").append(String.join(" | ", headers)).append(" |\n");
            sb.append("|").append(" --- |".repeat(headers.size())).append("\n");
            for (List<String> row : rows) {
                sb.append("| ").append(String.join(" | ", row)).append(" |\n");
            }
            sb.append("\n");
        });
    }

    @Contract(pure = true)
    public static @NotNull String bold(String text) { return "**" + text + "**"; }
    @Contract(pure = true)
    public static @NotNull String italic(String text) { return "*" + text + "*"; }
    @Contract(pure = true)
    public static @NotNull String code(String text) { return "`" + text + "`"; }
    @Contract(pure = true)
    public static @NotNull String link(String title, String url) { return "[" + title + "](" + url + ")"; }
    @Contract(pure = true)
    public static @NotNull String strike(String text) { return "~~" + text + "~~"; }

    public MDDocument build() { return this.document; }
    public String render() { return this.document.render(); }
    public String buildString() { return render(); }

}
