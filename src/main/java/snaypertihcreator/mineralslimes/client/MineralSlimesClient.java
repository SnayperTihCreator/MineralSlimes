package snaypertihcreator.mineralslimes.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.client.block.CorralRenderer;
import snaypertihcreator.mineralslimes.client.block.InductorRenderer;
import snaypertihcreator.mineralslimes.client.entity.QuantumSlimeRenderer;
import snaypertihcreator.mineralslimes.client.entity.SlimeRenderer;
import snaypertihcreator.mineralslimes.client.entity.WaterBulletRenderer;
import snaypertihcreator.mineralslimes.client.item.VakPakRenderer;
import snaypertihcreator.mineralslimes.client.models.FenceModelRegister;
import snaypertihcreator.mineralslimes.client.models.WaterBulletModel;
import snaypertihcreator.mineralslimes.client.texture.AnimatedTextureManager;
import snaypertihcreator.mineralslimes.common.blockentity.ModBlockEntity;
import snaypertihcreator.mineralslimes.common.entity.ModEntities;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.items.ModItems;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

@Mod(value = MineralSlimes.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = MineralSlimes.MODID, value = Dist.CLIENT)
public class MineralSlimesClient {

    public MineralSlimesClient(@NotNull ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        FenceModelRegister.registerModel(event);
    }

    @SubscribeEvent
    public static void onBakingCompleted(ModelEvent.BakingCompleted event) {
        FenceModelRegister.bake(event);
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event){
        event.registerLayerDefinition(WaterBulletModel.LAYER, WaterBulletModel::createLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (var slime: ModSlimes.all())
            if (slime.defaultRender()) event.registerEntityRenderer(slime.entityType(),
                        context -> new SlimeRenderer<>(context, slime.slimeType()));

        event.registerEntityRenderer(ModSlimes.QUANTUM.entityType(), QuantumSlimeRenderer::new);
        event.registerEntityRenderer(ModEntities.WATER_BULLET.get(), WaterBulletRenderer::new);

        event.registerBlockEntityRenderer(ModBlockEntity.CORRAL_BE.get(), CorralRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntity.INDUCTOR_BE.get(), InductorRenderer::new);
    }



    @SubscribeEvent
    public static void onRegisterExtensions(@NotNull RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private VakPakRenderer renderer;

            @Override
            public @NotNull BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) this.renderer = new VakPakRenderer();
                return this.renderer;
            }

            @Override
            public @NotNull HumanoidModel.ArmPose getArmPose(@NotNull LivingEntity e, @NotNull InteractionHand hand, @NotNull ItemStack valpak) {
                return HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
        }, ModItems.VAK_PAK.get());
    }

    @SubscribeEvent
    public static void onClientSetup(@NotNull FMLClientSetupEvent event) {}

    @SubscribeEvent
    public static void onRegisterReload(@NotNull RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new ListAnimationLoader());
        AnimatedTextureManager.onRegisterReload(event);
    }

    public static class ListAnimationLoader implements ResourceManagerReloadListener {
        public static final List<ResourceLocation> ANIMATIONS = new ArrayList<>();
        private static final Gson GSON = new Gson();

        private static final ResourceLocation FILE = modLoc("animations.json");

        @Override
        public void onResourceManagerReload(@NotNull ResourceManager resourceManager) {
            ANIMATIONS.clear();
            Optional<Resource> resource = resourceManager.getResource(FILE);

            if (resource.isPresent()) {
                try (Reader reader = resource.get().openAsReader()) {
                    JsonObject json = GSON.fromJson(reader, JsonObject.class);
                    JsonArray entries = json.getAsJsonArray("animation");

                    for (JsonElement element : entries) {
                        ResourceLocation loc = ResourceLocation.parse(element.getAsString());
                        ANIMATIONS.add(loc);
                        AnimatedTextureManager.register(loc);
                    }
                    MineralSlimes.LOGGER.info("Loaded {} animations", ANIMATIONS.size());
                } catch (Exception e) {
                    MineralSlimes.LOGGER.error("Failed to load animations from {}", resource.get(), e);
                }
            } else {
                MineralSlimes.LOGGER.warn("Not found {} ", FILE);
            }
        }
    }
}
