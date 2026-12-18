package dev.lantern.projector.core;

@FunctionalInterface
public interface Surface {

    SurfaceHit cast(Vec3 origin, Vec3 direction, double maxDistance);

    default SurfaceHit cast(double ox, double oy, double oz,
                            double dx, double dy, double dz,
                            double maxDistance) {
        return cast(new Vec3(ox, oy, oz), new Vec3(dx, dy, dz), maxDistance);
    }
}
