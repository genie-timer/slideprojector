package dev.lantern.projector.core;

public record Projection(
        int sampleU,
        int sampleV,
        Vec3 point,
        Vec3 normal,
        int argb,
        double distance,
        String label,
        int blockX,
        int blockY,
        int blockZ) {
}
