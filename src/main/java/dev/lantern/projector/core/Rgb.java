package dev.lantern.projector.core;

public final class Rgb {

    private Rgb() {
    }

    public static int alpha(int argb) {
        return (argb >>> 24) & 0xFF;
    }

    public static int red(int argb) {
        return (argb >>> 16) & 0xFF;
    }

    public static int green(int argb) {
        return (argb >>> 8) & 0xFF;
    }

    public static int blue(int argb) {
        return argb & 0xFF;
    }

    public static int pack(int a, int r, int g, int b) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }

    public static int opaque(int argb) {
        return pack(0xFF, red(argb), green(argb), blue(argb));
    }

    public static int lerp(int a, int b, double t) {
        return pack(
                (int) Math.round(alpha(a) + (alpha(b) - alpha(a)) * t),
                (int) Math.round(red(a) + (red(b) - red(a)) * t),
                (int) Math.round(green(a) + (green(b) - green(a)) * t),
                (int) Math.round(blue(a) + (blue(b) - blue(a)) * t));
    }

    public static double distance(int argbA, int argbB) {
        double r1 = red(argbA), g1 = green(argbA), b1 = blue(argbA);
        double r2 = red(argbB), g2 = green(argbB), b2 = blue(argbB);
        double rMean = (r1 + r2) * 0.5;
        double dr = r1 - r2;
        double dg = g1 - g2;
        double db = b1 - b2;
        return Math.sqrt((2.0 + rMean / 256.0) * dr * dr + 4.0 * dg * dg + (2.0 + (255.0 - rMean) / 256.0) * db * db);
    }

    public static double luminance(int argb) {
        return 0.2126 * red(argb) + 0.7152 * green(argb) + 0.0722 * blue(argb);
    }

    public static String toHex(int argb) {
        return String.format(java.util.Locale.ROOT, "#%08X", argb);
    }
}
