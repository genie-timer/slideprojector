package dev.lantern.projector.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FaceAccumulator {

    private static final int BITS = 17;
    private static final long MASK = (1L << BITS) - 1L;

    public record BlockFace(int blockX, int blockY, int blockZ, Vec3 normal, int argb, int samples) {
    }

    private final Map<Long, Acc> map = new HashMap<>();
    private final int originX;
    private final int originY;
    private final int originZ;
    private int hits;

    public FaceAccumulator() {
        this(0, 0, 0);
    }

    public FaceAccumulator(Vec3 origin) {
        this((int) Math.floor(origin.x()), (int) Math.floor(origin.y()), (int) Math.floor(origin.z()));
    }

    public FaceAccumulator(int originX, int originY, int originZ) {
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
    }

    public boolean add(int x, int y, int z, Vec3 normal, int argb) {
        int face = faceIndex(normal);
        if (face < 0 || Rgb.alpha(argb) < 8) {
            return false;
        }
        hits++;
        long key = key(x, y, z, face);
        Acc acc = map.get(key);
        if (acc == null) {
            map.put(key, new Acc(x, y, z, face, argb));
        } else {
            acc.add(argb);
        }
        return true;
    }

    public int hits() {
        return hits;
    }

    public int faceCount() {
        return map.size();
    }

    public List<BlockFace> faces() {
        List<BlockFace> out = new ArrayList<>(map.size());
        for (Acc acc : map.values()) {
            out.add(acc.toFace());
        }
        return out;
    }

    public static int faceIndex(Vec3 n) {
        if (n.x() > 0.5) {
            return 0;
        }
        if (n.x() < -0.5) {
            return 1;
        }
        if (n.y() > 0.5) {
            return 2;
        }
        if (n.y() < -0.5) {
            return 3;
        }
        if (n.z() > 0.5) {
            return 4;
        }
        if (n.z() < -0.5) {
            return 5;
        }
        return -1;
    }

    private static Vec3 normalOf(int face) {
        return switch (face) {
            case 0 -> new Vec3(1, 0, 0);
            case 1 -> new Vec3(-1, 0, 0);
            case 2 -> new Vec3(0, 1, 0);
            case 3 -> new Vec3(0, -1, 0);
            case 4 -> new Vec3(0, 0, 1);
            default -> new Vec3(0, 0, -1);
        };
    }

    private long key(int x, int y, int z, int face) {
        long dx = (x - originX) & MASK;
        long dy = (y - originY) & MASK;
        long dz = (z - originZ) & MASK;
        return (dx << (BITS * 2 + 3)) | (dy << (BITS + 3)) | (dz << 3) | face;
    }

    private static final class Acc {
        private final int x;
        private final int y;
        private final int z;
        private final int face;
        private long r;
        private long g;
        private long b;
        private long count;

        private Acc(int x, int y, int z, int face, int argb) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.face = face;
            this.r = Rgb.red(argb);
            this.g = Rgb.green(argb);
            this.b = Rgb.blue(argb);
            this.count = 1;
        }

        private void add(int argb) {
            r += Rgb.red(argb);
            g += Rgb.green(argb);
            b += Rgb.blue(argb);
            count++;
        }

        private BlockFace toFace() {
            long n = Math.max(1, count);
            int argb = Rgb.pack(255, (int) (r / n), (int) (g / n), (int) (b / n));
            return new BlockFace(x, y, z, normalOf(face), argb, (int) count);
        }
    }
}
