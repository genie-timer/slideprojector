package dev.lantern.projector.core;

public record ProjectorSpec(
        Vec3 pos,
        double yawDeg,
        double pitchDeg,
        double rollDeg,
        double fovDeg,
        double imageDistance,
        double nearDistance,
        double farDistance) {

    public ProjectorSpec {
        if (pos == null) {
            throw new IllegalArgumentException("pos must not be null");
        }
        if (!(fovDeg > 0.0 && fovDeg < 179.0)) {
            throw new IllegalArgumentException("fov must be in (0, 179) degrees, got " + fovDeg);
        }
        if (!(imageDistance > 0.0)) {
            throw new IllegalArgumentException("imageDistance must be greater than 0");
        }
        if (nearDistance < 0.0 || farDistance <= nearDistance) {
            throw new IllegalArgumentException("Invalid distance range: near=" + nearDistance + ", far=" + farDistance);
        }
    }

    public double tanHalfHorizontal() {
        return Math.tan(Math.toRadians(fovDeg) * 0.5);
    }

    public Vec3 forward() {
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        double cp = Math.cos(pitch);
        return new Vec3(-Math.sin(yaw) * cp, -Math.sin(pitch), Math.cos(yaw) * cp).normalize();
    }

    public Vec3 right() {
        return forward().cross(Vec3.UP).normalize();
    }

    public Vec3 up() {
        return right().cross(forward()).normalize();
    }

    public Vec3 direction(double u, double v, double aspect) {
        double tanH = tanHalfHorizontal();
        double du = 2.0 * u - 1.0;
        double dv = 1.0 - 2.0 * v;           
        if (rollDeg != 0.0) {
            double rho = Math.toRadians(rollDeg);
            double c = Math.cos(rho);
            double s = Math.sin(rho);
            double ru = du * c - dv * s;
            double rv = du * s + dv * c;
            du = ru;
            dv = rv;
        }
        double sx = du * tanH;
        double sy = dv * tanH / aspect;
        return forward().add(right().mul(sx)).add(up().mul(sy)).normalize();
    }

    public ProjectorSpec withPos(Vec3 p) {
        return new ProjectorSpec(p, yawDeg, pitchDeg, rollDeg, fovDeg, imageDistance, nearDistance, farDistance);
    }

    public ProjectorSpec withRotation(double yaw, double pitch) {
        return new ProjectorSpec(pos, yaw, pitch, rollDeg, fovDeg, imageDistance, nearDistance, farDistance);
    }

    public ProjectorSpec withRoll(double roll) {
        return new ProjectorSpec(pos, yawDeg, pitchDeg, roll, fovDeg, imageDistance, nearDistance, farDistance);
    }

    public ProjectorSpec withFov(double fov) {
        return new ProjectorSpec(pos, yawDeg, pitchDeg, rollDeg, fov, imageDistance, nearDistance, farDistance);
    }

    public ProjectorSpec withImageDistance(double distance) {
        return new ProjectorSpec(pos, yawDeg, pitchDeg, rollDeg, fovDeg, distance, nearDistance, farDistance);
    }

    public ProjectorSpec withRange(double near, double far) {
        return new ProjectorSpec(pos, yawDeg, pitchDeg, rollDeg, fovDeg, imageDistance, near, far);
    }

    public Vec3[] imagePlaneCorners(double aspect) {
        double width = 2.0 * imageDistance * tanHalfHorizontal();
        double height = width / aspect;
        Vec3 center = pos.add(forward().mul(imageDistance));
        Vec3 r = right().mul(width * 0.5);
        Vec3 u = up().mul(height * 0.5);
        return new Vec3[] {
                center.sub(r).add(u),  
                center.add(r).add(u),  
                center.add(r).sub(u),  
                center.sub(r).sub(u)   
        };
    }
}
