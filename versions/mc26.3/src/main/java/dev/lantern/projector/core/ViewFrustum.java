package dev.lantern.projector.core;

public final class ViewFrustum {

    private final Vec3 position;
    private final Vec3 forward;
    private final Vec3 right;
    private final Vec3 up;
    private final double tanHalfHorizontal;
    private final double tanHalfVertical;
    private final double near;
    private final double far;

    public ViewFrustum(Vec3 position, Vec3 forward, Vec3 up, double horizontalFovDeg,
                       double aspect, double near, double far) {
        this.position = position;
        this.forward = forward.normalize();
        this.right = this.forward.cross(up).normalize();
        this.up = this.right.cross(this.forward).normalize();
        double tanH = Math.tan(Math.toRadians(horizontalFovDeg) * 0.5);
        this.tanHalfHorizontal = tanH;
        this.tanHalfVertical = tanH / Math.max(0.1, aspect);
        this.near = near;
        this.far = far;
    }

    public boolean visible(Vec3 center, double radius) {
        return visible(center.x(), center.y(), center.z(), radius);
    }

    public boolean visible(double px, double py, double pz, double radius) {
        double dx = px - position.x();
        double dy = py - position.y();
        double dz = pz - position.z();
        double depth = dx * forward.x() + dy * forward.y() + dz * forward.z();
        if (depth + radius < near || depth - radius > far) {
            return false;
        }
        if (depth + radius <= 0.0) {
            return false;
        }
        double x = Math.abs(dx * right.x() + dy * right.y() + dz * right.z());
        double y = Math.abs(dx * up.x() + dy * up.y() + dz * up.z());
        double z = Math.max(depth, 0.0);
        return x - radius <= z * tanHalfHorizontal && y - radius <= z * tanHalfVertical;
    }
}
