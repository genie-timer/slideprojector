package dev.lantern.projector.core;

import java.util.Arrays;

public final class QuadGrid {

    public static final double MIN_CELL = 16.0;

    private static final double TARGET_MAX_AXIS = 128.0;

    private static final long MAX_CELLS = 4_000_000L;

    private final double cell;
    private final double cellInv;
    private final double cellRadius;
    private final double originX;
    private final double originY;
    private final double originZ;
    private final int nx;
    private final int ny;
    private final int nz;

    private final int[] head;
    private int[] next = new int[4096];
    private int[] occupied = new int[256];
    private int occupiedCount;
    private int size;

    private int[] cellStart;
    private int[] order;

    public QuadGrid(double cx, double cy, double cz, double radius) {
        double r = Math.max(MIN_CELL * 4.0, Math.abs(radius) + MIN_CELL * 2.0);
        if (r > 65536.0) {
            r = 65536.0;
        }
        double c = MIN_CELL;
        while ((2.0 * r * (1.0 / c)) + 1.0 > TARGET_MAX_AXIS) {
            c *= 2.0;
        }
        this.cell = c;
        this.cellInv = 1.0 / c;
        this.cellRadius = c * 0.8660254037844386;
        this.originX = cx - r;
        this.originY = cy - r;
        this.originZ = cz - r;
        int n = (int) Math.ceil((2.0 * r) / c) + 1;
        this.nx = n;
        this.ny = n;
        this.nz = n;
        long total = (long) nx * (long) ny * (long) nz;
        if (total > MAX_CELLS) {
            throw new IllegalArgumentException("QuadGrid has too many buckets: " + total);
        }
        this.head = new int[(int) total];
        Arrays.fill(this.head, -1);
    }

    public void add(int quadIndex, double x, double y, double z) {
        int ix = clampCell((int) Math.floor((x - originX) * cellInv), nx);
        int iy = clampCell((int) Math.floor((y - originY) * cellInv), ny);
        int iz = clampCell((int) Math.floor((z - originZ) * cellInv), nz);
        int cell = (ix * ny + iy) * nz + iz;

        if (quadIndex >= next.length) {
            int cap = next.length;
            while (cap <= quadIndex) {
                cap <<= 1;
            }
            next = Arrays.copyOf(next, cap);
        }
        int old = head[cell];
        if (old < 0) {
            if (occupiedCount >= occupied.length) {
                occupied = Arrays.copyOf(occupied, occupied.length << 1);
            }
            occupied[occupiedCount++] = cell;
        }
        next[quadIndex] = old;
        head[cell] = quadIndex;
        size++;
    }

    public void clear() {
        if (size == 0) {
            return;
        }
        for (int i = 0; i < occupiedCount; i++) {
            head[occupied[i]] = -1;
        }
        occupiedCount = 0;
        size = 0;
        cellStart = null;
        order = null;
    }

    public void finish() {
        int nc = occupiedCount;
        cellStart = new int[nc + 1];
        if (nc == 0 || size == 0) {
            order = new int[0];
            return;
        }
        for (int r = 0; r < nc; r++) {
            int n = 0;
            for (int q = head[occupied[r]]; q >= 0; q = next[q]) {
                n++;
            }
            cellStart[r] = n;
        }
        int acc = 0;
        for (int r = 0; r < nc; r++) {
            int n = cellStart[r];
            cellStart[r] = acc;
            acc += n;
        }
        cellStart[nc] = acc;
        order = new int[acc];
        for (int r = 0; r < nc; r++) {
            int cell = occupied[r];
            int pos = cellStart[r];
            for (int q = head[cell]; q >= 0; q = next[q]) {
                order[pos++] = q;
            }
        }
    }

    public int[] order() {
        return order;
    }

    public void discardOrder() {
        order = null;
    }

    public boolean isIndexed() {
        return cellStart != null;
    }

    public int cellStart(int r) {
        return cellStart[r];
    }

    public int cellEnd(int r) {
        return cellStart[r + 1];
    }

    public int cellAt(int r) {
        return occupied[r];
    }

    private static int clampCell(int v, int n) {
        if (v < 0) {
            return 0;
        }
        return v >= n ? n - 1 : v;
    }


    public int size() {
        return size;
    }

    public int occupiedCount() {
        return occupiedCount;
    }

    public int[] occupiedCells() {
        return occupied;
    }

    public int[] heads() {
        return head;
    }

    public int[] nexts() {
        return next;
    }

    public int nx() {
        return nx;
    }

    public int ny() {
        return ny;
    }

    public int nz() {
        return nz;
    }

    public double originX() {
        return originX;
    }

    public double originY() {
        return originY;
    }

    public double originZ() {
        return originZ;
    }

    public double centerX(int cell) {
        int ix = cell / (ny * nz);
        return originX + (ix + 0.5) * this.cell;
    }

    public double centerY(int cell) {
        int rem = cell % (ny * nz);
        int iy = rem / nz;
        return originY + (iy + 0.5) * this.cell;
    }

    public double centerZ(int cell) {
        int iz = cell % nz;
        return originZ + (iz + 0.5) * this.cell;
    }

    public double cellSize() {
        return cell;
    }

    public double cellRadius() {
        return cellRadius;
    }
}
