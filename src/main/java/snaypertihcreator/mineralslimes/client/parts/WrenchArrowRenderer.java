package snaypertihcreator.mineralslimes.client.parts;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.ModTags;
import snaypertihcreator.mineralslimes.common.blockentity.CorralBlockEntity;
import snaypertihcreator.mineralslimes.common.fence.FencePart;
import snaypertihcreator.mineralslimes.common.fence.helpers.FPartGeo;
import snaypertihcreator.mineralslimes.common.fence.parts.EmitterPart;

public final class WrenchArrowRenderer {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private WrenchArrowRenderer() {}

    private static BlockPos focusPos = null;
    private static float focusAngle = 0F;

    public static void onPartClicked(@NotNull BlockPos pos, float angle) {
        focusPos = pos.immutable();
        focusAngle = angle;
    }

    public static void clearFocus() {
        focusPos = null;
    }

    public static void tryRender(BlockPos blockPos, PoseStack pose, MultiBufferSource buffers) {
        if (focusPos == null || !focusPos.equals(blockPos)) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) { clearFocus(); return; }

        if (!player.getMainHandItem().is(ModTags.Items.WRENCH) && !player.getOffhandItem().is(ModTags.Items.WRENCH)) {
            clearFocus();
            return;
        }

        if (mc.screen != null) { clearFocus(); return; }

        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS
                || !hit.getBlockPos().equals(blockPos)) {
            clearFocus();
            return;
        }

        if (!(mc.level.getBlockEntity(blockPos) instanceof CorralBlockEntity corral)) {
            clearFocus();
            return;
        }

        FencePart focus = corral.getPartNear(focusAngle, FPartGeo.STEP);
        if (focus == null) { clearFocus(); return; }
        focusAngle = focus.getAngle();

        Vec3 u = FPartGeo.facing(focus.getAngle());
        Vec3 norm = new Vec3(-u.z, 0, u.x);

        double start = Math.max(0.25, EmitterPart.ATTACHED_RADIUS - 0.25);
        Vec3 o = new Vec3(0.5 + u.x * start, 0.55, 0.5 + u.z * start);

        var p = pose.last();
        VertexConsumer buf = buffers.getBuffer(RenderType.debugQuads());
        arrow(buf, p, o, u, norm);
        arrow(buf, p, o, u, UP);
    }

    @Contract(value = "_, _, _, _, _ -> new", pure = true)
    private static @NotNull Vec3 p(@NotNull Vec3 o, @NotNull Vec3 u, @NotNull Vec3 v, double du, double dv) {
        return new Vec3(o.x + u.x * du + v.x * dv, o.y + u.y * du + v.y * dv, o.z + u.z * du + v.z * dv);
    }

    private static void arrow(VertexConsumer buf, PoseStack.Pose pose, Vec3 o, Vec3 u, Vec3 v) {
        quad(buf, pose, o, u, v, 0.05, 0.30, 0.035);
        tri(buf, pose, o, u, v, 0.30, 0.48, 0.11);
    }

    private static void vert(@NotNull VertexConsumer buf, PoseStack.Pose pose, @NotNull Vec3 pos) {
        buf.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z).setColor(64, 224, 255, 185);
    }

    @SuppressWarnings("SameParameterValue")
    private static void quad(VertexConsumer buf, PoseStack.Pose pose, Vec3 o, Vec3 u, Vec3 v, double u0, double u1, double w) {
        Vec3 a = p(o, u, v, u0, w), b = p(o, u, v, u1, w), c = p(o, u, v, u1, -w), d = p(o, u, v, u0, -w);
        vert(buf, pose, a); vert(buf, pose, b); vert(buf, pose, c); vert(buf, pose, d);
        vert(buf, pose, d); vert(buf, pose, c); vert(buf, pose, b); vert(buf, pose, a);
    }

    @SuppressWarnings("SameParameterValue")
    private static void tri(VertexConsumer buf, PoseStack.Pose pose, Vec3 o, Vec3 u, Vec3 v, double u0, double uTip, double w) {
        Vec3 l = p(o, u, v, u0, w), r = p(o, u, v, u0, -w), t = p(o, u, v, uTip, 0);
        vert(buf, pose, l); vert(buf, pose, t); vert(buf, pose, t); vert(buf, pose, r);
        vert(buf, pose, r); vert(buf, pose, t); vert(buf, pose, t); vert(buf, pose, l);
    }
}