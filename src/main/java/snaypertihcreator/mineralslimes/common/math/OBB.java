package snaypertihcreator.mineralslimes.common.math;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record OBB(Vec3 start, Vec3 end, Vec3 dir, Vec3 normal, double y0, double y1, double length, AABB boundingBox) {
    public static final double DEFAULT_SURFACE = 0.06;
    public static final double DEFAULT_DETECT = 0.5;

    @Nullable
    public static OBB create(@NotNull Vec3 start, @NotNull Vec3 end, double y0, double y1) {
        double dx = end.x - start.x;
        double dz = end.z - start.z;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.2) return null;

        Vec3 dir = new Vec3(dx / len, 0, dz / len);
        Vec3 normal = new Vec3(-dir.z, 0, dir.x);

        AABB box = new AABB(
                Math.min(start.x, end.x) - 0.6, y0 - 0.5,
                Math.min(start.z, end.z) - 0.6,
                Math.max(start.x, end.x) + 0.6, y1 + 0.5,
                Math.max(start.z, end.z) + 0.6
        );

        return new OBB(start, end, dir, normal, y0, y1, len, box);
    }

    @SuppressWarnings("UnusedReturnValue")
    public boolean collide(@NotNull LivingEntity e) {
        AABB bb = e.getBoundingBox();
        if (bb.maxY <= y0 || bb.minY >= y1) return false;

        double halfW = e.getBbWidth() * 0.5;

        double relX = e.getX() - start.x;
        double relZ = e.getZ() - start.z;
        double t = relX * dir.x + relZ * dir.z;
        if (t < -halfW || t > length + halfW) return false;

        double d = relX * normal.x + relZ * normal.z;
        if (Math.abs(d) >= DEFAULT_DETECT + halfW) return false;

        double s = d >= 0 ? 1.0 : -1.0;

        double prevRelX = e.xo - start.x;
        double prevRelZ = e.zo - start.z;
        double pd = prevRelX * normal.x + prevRelZ * normal.z;

        if (Math.abs(pd) <= 1.5 && Math.signum(pd) != 0 && Math.signum(pd) != Math.signum(d)) {
            double pt = prevRelX * dir.x + prevRelZ * dir.z;
            if (pt >= 0 && pt <= length && e.yo >= y0 && e.yo <= y1) {
                e.setPos(e.xo, e.yo, e.zo);
                return true;
            }
        }

        Vec3 dm = e.getDeltaMovement();
        double vInto = (dm.x * normal.x + dm.z * normal.z) * s;
        if (vInto < 0) {
            e.setDeltaMovement(dm.x - normal.x * (s * vInto), dm.y, dm.z - normal.z * (s * vInto));
        }

        double surface = DEFAULT_SURFACE + halfW;
        if (Math.abs(d) < surface) {
            double shift = surface * s - d;
            e.setPos(e.getX() + normal.x * shift, e.getY(), e.getZ() + normal.z * shift);
        }

        e.hurtMarked = true;
        return true;
    }
}