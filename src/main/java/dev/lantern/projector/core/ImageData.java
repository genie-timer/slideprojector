package dev.lantern.projector.core;

public record ImageData(int width, int height, int[] argb) {

    public ImageData {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Invalid image dimensions: " + width + "x" + height);
        }
        if (argb == null || argb.length != width * height) {
            throw new IllegalArgumentException("Pixel array length does not match image dimensions");
        }
    }

    public int pixel(int x, int y) {
        return argb[y * width + x];
    }

    public int averageRegion(double u0, double v0, double u1, double v1) {
        int x0 = (int) Math.floor(u0 * width);
        int x1 = (int) Math.ceil(u1 * width);
        int y0 = (int) Math.floor(v0 * height);
        int y1 = (int) Math.ceil(v1 * height);
        if (x1 <= x0) {
            x1 = x0 + 1;
        }
        if (y1 <= y0) {
            y1 = y0 + 1;
        }
        x0 = Math.max(0, Math.min(width - 1, x0));
        y0 = Math.max(0, Math.min(height - 1, y0));
        x1 = Math.max(x0 + 1, Math.min(width, x1));
        y1 = Math.max(y0 + 1, Math.min(height, y1));

        long sa = 0, sr = 0, sg = 0, sb = 0, sw = 0;
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int p = argb[y * width + x];
                int a = Rgb.alpha(p);
                sa += (long) a;
                sr += (long) Rgb.red(p) * a;
                sg += (long) Rgb.green(p) * a;
                sb += (long) Rgb.blue(p) * a;
                sw += a;
            }
        }
        int count = (x1 - x0) * (y1 - y0);
        int avgA = (int) (sa / count);
        if (sw == 0) {
            return Rgb.pack(0, 0, 0, 0);
        }
        return Rgb.pack(avgA, (int) (sr / sw), (int) (sg / sw), (int) (sb / sw));
    }
}
