package snaypertihcreator.mineralslimes;

import guideme.Guide;
import guideme.compiler.TagCompiler;
import guideme.scene.element.SceneElementTagCompiler;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.ModContainer;
import snaypertihcreator.mineralslimes.common.ModDataComponents;
import snaypertihcreator.mineralslimes.common.blockentity.ModBlockEntity;
import snaypertihcreator.mineralslimes.common.blocks.ModBlocks;
import snaypertihcreator.mineralslimes.common.effects.ModEffects;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.fence.ModPartTypes;
import snaypertihcreator.mineralslimes.common.guide.SlimeContextTag;
import snaypertihcreator.mineralslimes.common.guide.SlimeSceneElement;
import snaypertihcreator.mineralslimes.common.guide.TableBorderedTag;
import snaypertihcreator.mineralslimes.common.guide.TableBorderlessTag;
import snaypertihcreator.mineralslimes.common.items.ModCreativeTabs;
import snaypertihcreator.mineralslimes.common.config.Config;
import snaypertihcreator.mineralslimes.common.entity.ModEntities;
import snaypertihcreator.mineralslimes.common.items.ModItems;
import snaypertihcreator.mineralslimes.common.recipes.ModRecipes;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;


@Mod(MineralSlimes.MODID)
public class MineralSlimes {
    public static final String MODID = "mineralslimes";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final ResourceLocation GUIDE_ID = modLoc("wiki");
    public static final String WIKI_FOLDER = "slimewiki";

    public MineralSlimes(IEventBus modEventBus, @NotNull ModContainer modContainer) {
        ModDataComponents.COMPONENTS.register(modEventBus);
        ModUpgradeTypes.UPGRADE_TYPES.register(modEventBus);
        ModEffects.MOB_EFFECTS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModPartTypes.FENCE_PART_TYPE.register(modEventBus);
        ModBlockEntity.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModSlimes.SLIME_TYPE.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModRecipes.SERIALIZERS.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        if (FMLEnvironment.dist.isClient())
            Guide.builder(GUIDE_ID).folder(WIKI_FOLDER)
                .extension(TagCompiler.EXTENSION_POINT, new SlimeContextTag())
                .extension(TagCompiler.EXTENSION_POINT, new TableBorderlessTag())
                .extension(TagCompiler.EXTENSION_POINT, new TableBorderedTag())
                .extension(SceneElementTagCompiler.EXTENSION_POINT, new SlimeSceneElement())
                .build();
    }

    @Contract("_ -> new")
    public static @NotNull ResourceLocation modLoc(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
