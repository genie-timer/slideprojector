package dev.lantern.projector.core;

public record Quad(
        Vec3 center,
        Vec3 tangent,
        Vec3 bitangent,
        double halfWidth,
        double halfHeight,
        int argb) {
}
