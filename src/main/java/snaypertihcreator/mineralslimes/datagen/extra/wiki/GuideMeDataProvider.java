package snaypertihcreator.mineralslimes.datagen.extra.wiki;

import com.google.common.hash.Hashing;
import net.minecraft.Util;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public abstract class GuideMeDataProvider implements DataProvider {
    protected final PackOutput packOutput;
    protected final String modId;
    protected final String wikiFolder;

    public GuideMeDataProvider(PackOutput packOutput, String modId, String wikiFolder) {
        this.packOutput = packOutput;
        this.modId = modId;
        this.wikiFolder = wikiFolder;
    }

    @FunctionalInterface
    public interface GuidePageConsumer {
        void accept(@Nullable String langCode, String path, String content);

        default void accept(String path, String content) {
            accept(null, path, content);
        }

        default void accept(@Nullable String langCode, String path, @NotNull MDBuilder<?> builder) {
            accept(langCode, path, builder.render());
        }

        default void accept(String path, @NotNull MDBuilder<?> builder) {
            accept(null, path, builder.render());
        }

        default void accept(@Nullable String langCode, String path, @NotNull MDDocument document) {
            accept(langCode, path, document.render());
        }

        default void accept(String path, @NotNull MDDocument document) {
            accept(null, path, document.render());
        }
    }

    protected abstract void generateGuidePages(GuidePageConsumer consumer);

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput output) {
        List<CompletableFuture<?>> futures = new ArrayList<>();

        Path wikiRoot = this.packOutput.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
                .resolve(this.modId).resolve(this.wikiFolder);

        generateGuidePages((langCode, relativePath, content) -> {
            String normalized = relativePath.replace('\\', '/');
            while (normalized.startsWith("/"))
                normalized = normalized.substring(1);

            String cleanPath = normalized.contains(".") ? normalized : normalized + ".md";
            Path filePath;

            if (langCode == null || langCode.isBlank()) {
                filePath = wikiRoot.resolve(cleanPath);
            } else {
                String prefix = langCode.startsWith("_") ? langCode.toLowerCase() : "_" + langCode.toLowerCase();
                filePath = wikiRoot.resolve(prefix).resolve(cleanPath);
            }

            byte[] bytes = content.getBytes(StandardCharsets.UTF_8);

            futures.add(CompletableFuture.runAsync(() -> {
                try {
                    output.writeIfNeeded(filePath, bytes, Hashing.sha1().hashBytes(bytes));
                } catch (Exception e) {
                    throw new RuntimeException("Failed to write GuideME page: " + filePath, e);
                }
            }, Util.backgroundExecutor()));
        });

        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    @Override
    public @NotNull String getName() {
        return "GuideME Wiki Provider [" + modId + "/" + wikiFolder + "]";
    }
}