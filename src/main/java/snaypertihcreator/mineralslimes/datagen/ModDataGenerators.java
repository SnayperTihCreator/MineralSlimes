package snaypertihcreator.mineralslimes.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.datagen.lang.ModEnLangProvider;
import snaypertihcreator.mineralslimes.datagen.lang.ModRuLangProvider;
import snaypertihcreator.mineralslimes.datagen.tags.ModBlockTagsProvider;
import snaypertihcreator.mineralslimes.datagen.tags.ModEntityTagsProvider;
import snaypertihcreator.mineralslimes.datagen.tags.ModItemTagsProvider;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = MineralSlimes.MODID)
public class ModDataGenerators {

    @SubscribeEvent
    public static void gatherData(@NotNull GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper helper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> provider = event.getLookupProvider();
        boolean includeClient = event.includeClient();

        generator.addProvider(includeClient, new ModItemModelProvider(output, helper));
        generator.addProvider(includeClient, new ModEnLangProvider(output));
        generator.addProvider(includeClient, new ModRuLangProvider(output));
        generator.addProvider(includeClient, new ModSlimeAnimationProvider(output));
        generator.addProvider(includeClient, new ModAnimationsSearch(output));
        generator.addProvider(includeClient, new ModWikiProvider(output));

        boolean includeServer = event.includeServer();
        ModBlockTagsProvider blockTags = new ModBlockTagsProvider(output, provider, helper);
        generator.addProvider(includeServer, blockTags);
        generator.addProvider(includeServer, new ModItemTagsProvider(output, provider, blockTags.contentsGetter(), helper));
        generator.addProvider(includeServer, new ModEntityTagsProvider(output, provider, helper));
        generator.addProvider(includeServer, new ModRecipeProvider(output, provider));
        generator.addProvider(includeServer, new ModLootTableProvider(output, provider));
        generator.addProvider(includeServer, new ModAdvancementProvider(output, provider, helper));
    }
}
