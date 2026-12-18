package dev.lantern.projector.core;

public record SurfaceHit(
        Vec3 point,
        Vec3 normal,
        double distance,
        String label,
        int blockX,
        int blockY,
        int blockZ) {
}
