package snaypertihcreator.mineralslimes.client;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.blockentity.InductorBlockEntity;
import snaypertihcreator.mineralslimes.common.blockentity.InductorBlockEntity.OrientedWall;

@EventBusSubscriber(modid = MineralSlimes.MODID, value = Dist.CLIENT)
public final class FieldChunkRenderer {
    private static final int CHUNK_RADIUS = 2;
    private static final int EDGE_ALPHA = 90;
    private static final int MID_ALPHA = 200;
    private static final float HALF_THICKNESS = 0.025F; // Толщина стены поля = 5 см

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || ClientShaders.fieldWall == null) return;

        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(ModRenderTypes.FIELD_WALL);
        ChunkPos center = mc.player.chunkPosition();
        boolean visible = false;

        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);

        for (int cx = center.x - CHUNK_RADIUS; cx <= center.x + CHUNK_RADIUS; cx++) {
            for (int cz = center.z - CHUNK_RADIUS; cz <= center.z + CHUNK_RADIUS; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (var be : chunk.getBlockEntities().values()) {
                    if (be instanceof InductorBlockEntity ind && drawLinks(ind, level, pose, vc)) {
                        visible = true;
                    }
                }
            }
        }
        pose.popPose();

        if (visible) {
            float animTime = (float) ((System.currentTimeMillis() % 3600000L) / 1000.0);
            Uniform u = ClientShaders.fieldWall.getUniform("AnimTime");
            if (u != null) u.set(animTime);
            buffers.endBatch(ModRenderTypes.FIELD_WALL);
        }
    }

    private static boolean drawLinks(InductorBlockEntity be, ClientLevel level, PoseStack pose, VertexConsumer vc) {
        boolean visible = false;
        for (BlockPos other : be.getNeighbors()) {
            if (be.getBlockPos().compareTo(other) >= 0) continue;

            OrientedWall wall = be.getOrientedWall(level, other);
            if (wall != null) {
                renderOrientedWall(pose.last(), vc, wall);
                visible = true;
            }
        }
        return visible;
    }

    private static void renderOrientedWall(PoseStack.Pose pose, VertexConsumer vc, OrientedWall wall) {
        Vec3 start = wall.start();
        Vec3 end = wall.end();
        Vec3 norm = wall.normal().scale(HALF_THICKNESS);

        // 4 угла основания призмы в горизонтальной плоскости (XZ)
        float ax = (float) (start.x - norm.x);
        float az = (float) (start.z - norm.z);

        float bx = (float) (end.x - norm.x);
        float bz = (float) (end.z - norm.z);

        float cx = (float) (end.x + norm.x);
        float cz = (float) (end.z + norm.z);

        float dx = (float) (start.x + norm.x);
        float dz = (float) (start.z + norm.z);

        float y0 = (float) wall.y0();
        float y1 = (float) wall.y1();
        float ym = (y0 + y1) * 0.5F;

        float length = (float) start.distanceTo(end);
        float endCapU = HALF_THICKNESS * 2.0F;

        verticalFace(pose, vc, ax, az, bx, bz, y0, ym, y1, 0.0F, length);
        verticalFace(pose, vc, cx, cz, dx, dz, y0, ym, y1, 0.0F, length);

        verticalFace(pose, vc, dx, dz, ax, az, y0, ym, y1, 0.0F, endCapU);
        verticalFace(pose, vc, bx, bz, cx, cz, y0, ym, y1, 0.0F, endCapU);

        capFace(pose, vc, ax, az, bx, bz, cx, cz, dx, dz, y1);
        capFace(pose, vc, ax, az, dx, dz, cx, cz, bx, bz, y0);
    }

    private static void verticalFace(PoseStack.Pose pose, VertexConsumer vc,
                                     float ax, float az, float bx, float bz,
                                     float y0, float ym, float y1,
                                     float u0, float u1) {
        float v0 = 0.0F;
        float vm = ym - y0;
        float v1 = y1 - y0;

        vc.addVertex(pose, ax, y0, az).setUv(u0, v0).setColor(255, 255, 255, EDGE_ALPHA);
        vc.addVertex(pose, bx, y0, bz).setUv(u1, v0).setColor(255, 255, 255, EDGE_ALPHA);
        vc.addVertex(pose, bx, ym, bz).setUv(u1, vm).setColor(255, 255, 255, MID_ALPHA);
        vc.addVertex(pose, ax, ym, az).setUv(u0, vm).setColor(255, 255, 255, MID_ALPHA);

        vc.addVertex(pose, ax, ym, az).setUv(u0, vm).setColor(255, 255, 255, MID_ALPHA);
        vc.addVertex(pose, bx, ym, bz).setUv(u1, vm).setColor(255, 255, 255, MID_ALPHA);
        vc.addVertex(pose, bx, y1, bz).setUv(u1, v1).setColor(255, 255, 255, EDGE_ALPHA);
        vc.addVertex(pose, ax, y1, az).setUv(u0, v1).setColor(255, 255, 255, EDGE_ALPHA);
    }

    private static void capFace(PoseStack.Pose pose, @NotNull VertexConsumer vc,
                                float x0, float z0, float x1, float z1,
                                float x2, float z2, float x3, float z3,
                                float y) {
        vc.addVertex(pose, x0, y, z0).setUv(0.0F, 0.0F).setColor(255, 255, 255, MID_ALPHA);
        vc.addVertex(pose, x1, y, z1).setUv(1.0F, 0.0F).setColor(255, 255, 255, MID_ALPHA);
        vc.addVertex(pose, x2, y, z2).setUv(1.0F, 1.0F).setColor(255, 255, 255, MID_ALPHA);
        vc.addVertex(pose, x3, y, z3).setUv(0.0F, 1.0F).setColor(255, 255, 255, MID_ALPHA);
    }
}