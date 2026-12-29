package snaypertihcreator.mineralslimes.datagen;

import net.minecraft.advancements.*;
import net.minecraft.advancements.critereon.ImpossibleTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import snaypertihcreator.mineralslimes.LangKeys;
import snaypertihcreator.mineralslimes.common.items.ModItems;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

public class ModAdvancementProvider extends AdvancementProvider {

    public ModAdvancementProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> provider, ExistingFileHelper helper) {
        super(output, provider, helper, List.of((registries, saver, helper1) -> {
            var root = Advancement.Builder.recipeAdvancement().display(
                            ModItems.VAK_PAK.get(),
                            Component.translatable(LangKeys.AdvancementRootTitle),
                            Component.translatable(LangKeys.AdvancementRootDesc),
                            ResourceLocation.withDefaultNamespace("textures/gui/advancements/backgrounds/stone.png"),
                            AdvancementType.TASK,
                            false, false, false
                    )
                    .addCriterion("joined", PlayerTrigger.TriggerInstance.tick())
                    .save(saver, modLoc("root"), helper1);

            var unsafeSpider = Advancement.Builder.recipeAdvancement().parent(root).display(
                            Items.FERMENTED_SPIDER_EYE,
                            Component.translatable(LangKeys.AdvancementUnsafeSpTitle),
                            Component.translatable(LangKeys.AdvancementUnsafeSpDesc),
                            null, AdvancementType.TASK,
                            true, true, true
                    )
                    .addCriterion("vacuumed_spider", new Criterion<>(CriteriaTriggers.IMPOSSIBLE, new ImpossibleTrigger.TriggerInstance()))
                    .save(saver, modLoc("unsafe_spider"), helper1);


            Advancement.Builder.recipeAdvancement().parent(unsafeSpider).display(
                            ModItems.VAK_PAK.get(),
                            Component.translatable(LangKeys.AdvancementSafeUpTitle),
                            Component.translatable(LangKeys.AdvancementSafeUpDesc),
                            null, AdvancementType.GOAL,
                            true, true, true
                    )
                    .addCriterion("crafted_upgrade", new Criterion<>(CriteriaTriggers.IMPOSSIBLE, new ImpossibleTrigger.TriggerInstance()))
                    .save(saver, modLoc("safe_upgrade"), helper1);


        }));
    }
}
