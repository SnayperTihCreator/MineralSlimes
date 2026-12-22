package snaypertihcreator.mineralslimes.common.fence.helpers;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

public final class FPartGeo {
    public static final float CENTER = -1.0f;
    public static final int STEPS = 24;
    public static final float STEP = 360.0F/STEPS;
    private static final Function<Float, Vec3> FACING_CACHE = Util.memoize(angle -> {
        float snapped = snap(angle, STEP);
        double rad = Math.toRadians(snapped);
        return new Vec3(Math.sin(rad), 0, -Math.cos(rad));
    });

    public static Vec3 facing(float angle) {
        return FACING_CACHE.apply(angle);
    }

    public static @NotNull VoxelShape shapeAt(float angle, float radius, float halfWidth, float height) {
        Vec3 dir = facing(angle);
        double x = (0.5 + dir.x * radius) * 16.0;
        double z = (0.5 + dir.z * radius) * 16.0;
        return Block.box(x - halfWidth * 16, 0, z - halfWidth * 16, x + halfWidth * 16, height * 16, z + halfWidth * 16);
    }

    public static VoxelShape @NotNull [] circleShapes(float radius, float halfWidth, float height){
        VoxelShape[] shapes = new VoxelShape[STEPS];
        for (int i = 0; i < STEPS; i++)
            shapes[i] = shapeAt(i*STEP, radius, halfWidth, height);
        return shapes;
    }

    public static int angleIndex(float angle){
        return ((Math.round(angle/STEP)%STEPS) + STEPS)%STEPS;
    }

    public static float angleFrom(@NotNull BlockPos center, @NotNull Vec3 location){
        double dx = location.x - (center.getX() + 0.5);
        double dz = location.z - (center.getZ() + 0.5);
        float angle = (float) Math.toDegrees(Math.atan2(dx, -dz));
        return angle < 0? angle + 360F : angle;
    }

    public static float snap(float angle, float step) {
        return ((Math.round(angle / step) * step) % 360F + 360F) % 360F;
    }

    public static float normalizeAngle(float angle){
        return angle < 0 ? CENTER : ((angle % 360F) + 360F) % 360F;
    }
}
