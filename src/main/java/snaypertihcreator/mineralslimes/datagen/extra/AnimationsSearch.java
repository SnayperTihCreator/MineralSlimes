package snaypertihcreator.mineralslimes.datagen.extra;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public abstract class AnimationsSearch implements DataProvider {
    private final PackOutput output;
    private final String modId;
    private final List<String> foldersForSearch = new ArrayList<>();

    private static final String EXTENSION = ".mcmeta";

    public AnimationsSearch(PackOutput output, String modId) {
        this.output = output;
        this.modId = modId;
    }

    protected void addSearchFolder(String folder) {
        foldersForSearch.add(folder);
    }

    protected List<ResourceLocation> getAnimations(){
        return List.of();
    }
    @Override
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput cache) {
        Path assetsBaseDir = this.output.getOutputFolder().getParent().getParent().resolve("main/resources/assets").resolve(modId);
        List<ResourceLocation> foundLocations = new ArrayList<>();

        for (String folder : foldersForSearch) {
            Path searchDir = assetsBaseDir.resolve(folder);

            if (Files.exists(searchDir)) {
                try (Stream<Path> paths = Files.walk(searchDir)){
                    paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(EXTENSION))
                            .forEach(filePath -> {
                                String relativePath = assetsBaseDir.relativize(filePath).toString().replace("\\", "/").replace(".mcmeta", "");
                                ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(modId, relativePath);
                                foundLocations.add(loc);
                            });
                } catch (IOException e) {
                    throw new RuntimeException("Ошибка при сканировании папки: " + folder, e);
                }
            } else {
                MineralSlimes.LOGGER.warn("Папка пропущена (не найдена): {}", searchDir.toAbsolutePath());
            }
        }

        foundLocations.addAll(getAnimations());

        JsonObject rootJson = new JsonObject();
        JsonArray filesArray = new JsonArray();

        for (ResourceLocation loc : foundLocations) filesArray.add(loc.toString());
        rootJson.add("animation", filesArray);

        Path outputPath = this.output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(this.modId)
                .resolve("animations.json");
        return DataProvider.saveStable(cache, rootJson, outputPath);
    }

    @Override
    public @NotNull String getName() {
        return "Multi-Folder ResourceLocation Generator";
    }
}
