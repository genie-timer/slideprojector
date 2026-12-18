package dev.lantern.projector.core;

public final class QuadBuilder {

    public static final double HALF = 0.5;
    public static final double OFFSET = 0.002;

    private QuadBuilder() {
    }

    public static java.util.List<Quad> buildFromFaces(java.util.List<FaceAccumulator.BlockFace> faces) {
        return buildFromFaces(faces, OFFSET);
    }

    public static java.util.List<Quad> buildFromFaces(java.util.List<FaceAccumulator.BlockFace> faces, double offset) {
        java.util.List<Quad> quads = new java.util.ArrayList<>(faces.size());
        for (FaceAccumulator.BlockFace face : faces) {
            Vec3 n = face.normal();
            Vec3[] tb = basis(n);
            Vec3 center = new Vec3(face.blockX() + 0.5, face.blockY() + 0.5, face.blockZ() + 0.5)
                    .add(n.mul(0.5 + offset));
            quads.add(new Quad(center, tb[0], tb[1], HALF, HALF, face.argb()));
        }
        return quads;
    }

    private static Vec3[] basis(Vec3 n) {
        Vec3 helper = Math.abs(n.y()) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 tangent = n.cross(helper).normalize();
        Vec3 bitangent = n.cross(tangent).normalize();
        return new Vec3[] {tangent, bitangent};
    }
}
