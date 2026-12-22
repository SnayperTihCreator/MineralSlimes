package snaypertihcreator.mineralslimes.common.math;

public final class MathUtil {
    public static double roundHalfUp(double x, int n) {
        double f = Math.pow(10, n);
        return Math.round(x * f) / f;
    }
}
