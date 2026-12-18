package dev.lantern.projector.core;

public final class RayBasis {

    private final double fx;
    private final double fy;
    private final double fz;
    private final double rx;
    private final double ry;
    private final double rz;
    private final double ux;
    private final double uy;
    private final double uz;
    private final double tanH;
    private final double tanV;
    private final double cosRho;
    private final double sinRho;
    private final boolean rolled;

    public RayBasis(ProjectorSpec spec, double aspect) {
        Vec3 f = spec.forward();
        Vec3 r = f.cross(Vec3.UP).normalize();
        Vec3 u = r.cross(f).normalize();
        this.fx = f.x();
        this.fy = f.y();
        this.fz = f.z();
        this.rx = r.x();
        this.ry = r.y();
        this.rz = r.z();
        this.ux = u.x();
        this.uy = u.y();
        this.uz = u.z();
        this.tanH = Math.tan(Math.toRadians(spec.fovDeg()) * 0.5);
        this.tanV = tanH / Math.max(1.0e-6, aspect);
        double rho = Math.toRadians(spec.rollDeg());
        this.cosRho = Math.cos(rho);
        this.sinRho = Math.sin(rho);
        this.rolled = spec.rollDeg() != 0.0;
    }

    public void direction(double u01, double v01, double[] out) {
        double du = 2.0 * u01 - 1.0;
        double dv = 1.0 - 2.0 * v01;           
        if (rolled) {
            double ru = du * cosRho - dv * sinRho;
            double rv = du * sinRho + dv * cosRho;
            du = ru;
            dv = rv;
        }
        double sx = du * tanH;
        double sy = dv * tanV;
        double dx = fx + rx * sx + ux * sy;
        double dy = fy + ry * sx + uy * sy;
        double dz = fz + rz * sx + uz * sy;
        double inv = 1.0 / Math.sqrt(dx * dx + dy * dy + dz * dz);
        out[0] = dx * inv;
        out[1] = dy * inv;
        out[2] = dz * inv;
    }

    public Vec3 direction(double u01, double v01) {
        double[] tmp = new double[3];
        direction(u01, v01, tmp);
        return new Vec3(tmp[0], tmp[1], tmp[2]);
    }
}
