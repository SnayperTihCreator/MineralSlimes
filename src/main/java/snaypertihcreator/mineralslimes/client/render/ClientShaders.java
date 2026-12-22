package snaypertihcreator.mineralslimes.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;

import java.io.IOException;

import static snaypertihcreator.mineralslimes.MineralSlimes.modLoc;

@EventBusSubscriber(modid = MineralSlimes.MODID, value = Dist.CLIENT)
public final class ClientShaders {
    private ClientShaders() {}

    public static final ResourceLocation GLITCH_ENTITY_ID = modLoc("glitch_entity");
    public static final ResourceLocation GLITCH_ENTITY_TRANSLUCENT_ID = modLoc("glitch_entity_translucent");
    public static final ResourceLocation FIELD_WALL_ID = modLoc("field_wall");

    public static ShaderInstance glitchEntity;
    public static ShaderInstance glitchEntityTranslucent;
    public static ShaderInstance fieldWall;

    @SubscribeEvent
    public static void onRegisterShaders(@NotNull RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), GLITCH_ENTITY_TRANSLUCENT_ID, DefaultVertexFormat.NEW_ENTITY),
                shader -> glitchEntityTranslucent = shader);
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), GLITCH_ENTITY_ID, DefaultVertexFormat.NEW_ENTITY),
                shader -> glitchEntity = shader);
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), FIELD_WALL_ID, DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> fieldWall = shader);
    }






}
