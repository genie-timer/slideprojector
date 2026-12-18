package dev.lantern.projector.core;

import java.util.Arrays;

public final class QuadBuffer {

    public static final int STRIDE = 10;

    private float[] geometry = new float[STRIDE * 4096];
    private int[] colors = new int[4096];
    private int count;
    private final float halfEdge;

    public QuadBuffer(double edge) {
        this.halfEdge = (float) (edge * 0.5);
    }

    public int count() {
        return count;
    }

    public float halfEdge() {
        return halfEdge;
    }

    public float[] geometry() {
        return geometry;
    }

    public int[] colors() {
        return colors;
    }

    public void add(double cx, double cy, double cz,
                    double tx, double ty, double tz,
                    double bx, double by, double bz,
                    int argb) {
        add(cx, cy, cz, tx, ty, tz, bx, by, bz, argb, halfEdge);
    }

    public void add(double cx, double cy, double cz,
                    double tx, double ty, double tz,
                    double bx, double by, double bz,
                    int argb, double half) {
        if (count >= colors.length) {
            int capacity = Math.max(4096, colors.length * 2);
            geometry = Arrays.copyOf(geometry, capacity * STRIDE);
            colors = Arrays.copyOf(colors, capacity);
        }
        int o = count * STRIDE;
        geometry[o] = (float) cx;
        geometry[o + 1] = (float) cy;
        geometry[o + 2] = (float) cz;
        geometry[o + 3] = (float) tx;
        geometry[o + 4] = (float) ty;
        geometry[o + 5] = (float) tz;
        geometry[o + 6] = (float) bx;
        geometry[o + 7] = (float) by;
        geometry[o + 8] = (float) bz;
        geometry[o + 9] = (float) half;
        colors[count] = argb;
        count++;
    }

    public void reorder(int[] order) {
        if (order == null || order.length != count || count == 0) {
            return;
        }
        float[] newGeometry = new float[count * STRIDE];
        int[] newColors = new int[count];
        for (int k = 0; k < count; k++) {
            int src = order[k] * STRIDE;
            System.arraycopy(geometry, src, newGeometry, k * STRIDE, STRIDE);
            newColors[k] = colors[order[k]];
        }
        geometry = newGeometry;
        colors = newColors;
    }

    public void clear() {
        count = 0;
    }
}
