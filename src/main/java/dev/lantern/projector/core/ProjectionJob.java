package dev.lantern.projector.core;

import java.util.ArrayList;
import java.util.List;

public final class ProjectionJob {

    public static final double DEFAULT_EDGE = 1.0;

    private final ProjectorSpec spec;
    private final ImageData image;
    private final Surface surface;
    private final ProjectorEngine.Options options;
    private final int sampleWidth;
    private final int sampleHeight;
    private final double aspect;
    private final double offset;
    private final int maxQuads;
    private final double edge;

    private final QuadBuffer quads;
    private final FaceAccumulator accumulator;
    private final boolean blockMode;
    private final QuadGrid grid;
    private final RayBasis basis;
    private final double[] dirBuf = new double[3];
    private final double spacingCoef;
    private final double maxHalf;
    private static final double MIN_HALF = 0.025;
    private int cursor;
    private final int total;

    private int skippedGrazing;
    private int skippedNoHit;
    private int skippedNear;
    private int skippedFar;
    private int skippedTransparent;
    private int truncated;

    public ProjectionJob(ProjectorSpec spec, ImageData image, Surface surface,
                         int sampleWidth, int sampleHeight, ProjectorEngine.Options options,
                         double offset, int maxQuads, double edge, boolean blockMode) {
        this.spec = spec;
        this.image = image;
        this.surface = surface;
        this.blockMode = blockMode;
        this.accumulator = blockMode ? new FaceAccumulator(spec.pos()) : null;
        this.sampleWidth = Math.max(1, sampleWidth);
        this.sampleHeight = Math.max(1, sampleHeight);
        this.options = options;
        this.aspect = image.width() / (double) image.height();
        this.offset = offset;
        this.maxQuads = Math.max(1000, maxQuads);
        this.edge = Math.max(0.01, edge);
        this.quads = new QuadBuffer(this.edge);
        this.grid = new QuadGrid(spec.pos().x(), spec.pos().y(), spec.pos().z(), spec.farDistance());
        this.basis = new RayBasis(spec, this.aspect);
        double tanH = Math.tan(Math.toRadians(spec.fovDeg()) * 0.5);
        double tanV = tanH / Math.max(1.0e-6, this.aspect);
        this.spacingCoef = Math.max(
                2.0 * tanH / this.sampleWidth,
                2.0 * tanV / this.sampleHeight);
        this.maxHalf = this.edge * 0.5;
        this.total = this.sampleWidth * this.sampleHeight;
    }

    public int processed() {
        return cursor;
    }

    public boolean done() {
        return cursor >= total;
    }

    public double progress() {
        return total == 0 ? 1.0 : cursor / (double) total;
    }

    public QuadBuffer quads() {
        return quads;
    }

    public QuadGrid grid() {
        return grid;
    }

    public List<FaceAccumulator.BlockFace> faces() {
        return accumulator == null ? List.of() : accumulator.faces();
    }

    public boolean blockMode() {
        return blockMode;
    }

    public int quadCount() {
        return quads.count();
    }

    public int hits() {
        return quads.count();
    }

    public boolean step(int maxRays) {
        int budget = Math.max(1, maxRays);
        int end = Math.min(total, cursor + budget);
        for (; cursor < end; cursor++) {
            int u = cursor % sampleWidth;
            int v = cursor / sampleWidth;

            double u0 = u / (double) sampleWidth;
            double v0 = v / (double) sampleHeight;
            int argb = image.averageRegion(u0, v0, (u + 1.0) / sampleWidth, (v + 1.0) / sampleHeight);
            if (Rgb.alpha(argb) < 8) {
                skippedTransparent++;
                continue;
            }

            double cu = (u + 0.5) / sampleWidth;
            double cv = (v + 0.5) / sampleHeight;
            basis.direction(cu, cv, dirBuf);
            double dx = dirBuf[0];
            double dy = dirBuf[1];
            double dz = dirBuf[2];

            double nearD = Math.max(0.0, spec.nearDistance());
            double farD = spec.farDistance();
            Vec3 pos = spec.pos();
            double sx = pos.x() + dx * nearD;
            double sy = pos.y() + dy * nearD;
            double sz = pos.z() + dz * nearD;

            SurfaceHit hit = surface.cast(sx, sy, sz, dx, dy, dz, farD - nearD);
            if (hit == null) {
                skippedNoHit++;
                continue;
            }
            if (hit.distance() > farD - nearD) {
                skippedFar++;
                continue;
            }
            Vec3 n = hit.normal();
            if (blockMode) {
                accumulator.add(hit.blockX(), hit.blockY(), hit.blockZ(), n, argb);
                continue;
            }
            if (quads.count() >= maxQuads) {
                truncated++;
                continue;
            }
            double cosInc = Math.abs(dx * n.x() + dy * n.y() + dz * n.z());
            double distance = hit.distance() + nearD;
            double spacing = distance * spacingCoef;
            double incidence = Math.max(0.15, cosInc);
            double edgeLen = spacing * 1.5 / incidence;
            double distanceScale = Math.max(1.0, distance / Math.max(1.0, nearD));
            double relaxedMaxHalf = maxHalf * distanceScale / incidence;
            double half = Math.max(MIN_HALF, Math.min(relaxedMaxHalf, edgeLen * 0.5));
            addRawQuad(hit.point(), n, argb, offset, half);
        }
        return done();
    }

    private void addRawQuad(Vec3 p, Vec3 n, int argb, double offset, double half) {
        Vec3 helper = Math.abs(n.y()) > 0.9 ? new Vec3(1, 0, 0) : Vec3.UP;
        Vec3 t = n.cross(helper).normalize();
        Vec3 b = n.cross(t).normalize();
        double cx = p.x() + n.x() * offset;
        double cy = p.y() + n.y() * offset;
        double cz = p.z() + n.z() * offset;
        quads.add(cx, cy, cz, t.x(), t.y(), t.z(), b.x(), b.y(), b.z(), argb, half);
        grid.add(quads.count() - 1, cx, cy, cz);
    }

    public int skippedGrazing() {
        return skippedGrazing;
    }

    public int skippedNoHit() {
        return skippedNoHit;
    }

    public int skippedNear() {
        return skippedNear;
    }

    public int skippedFar() {
        return skippedFar;
    }

    public int skippedTransparent() {
        return skippedTransparent;
    }

    public int truncated() {
        return truncated;
    }
}
