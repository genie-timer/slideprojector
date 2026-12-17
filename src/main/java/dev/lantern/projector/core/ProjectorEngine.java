package dev.lantern.projector.core;

import java.util.ArrayList;
import java.util.List;

public final class ProjectorEngine {

    private ProjectorEngine() {
    }

    public record Options(boolean skipTransparent, boolean cullBackFaces) {

        public static final Options DEFAULT = new Options(true, true);
    }

    public static List<Projection> project(
            ProjectorSpec spec,
            ImageData image,
            Surface surface,
            int sampleWidth,
            int sampleHeight,
            Options options) {

        if (sampleWidth <= 0 || sampleHeight <= 0) {
            throw new IllegalArgumentException("Sampling resolution must be positive");
        }
        double aspect = image.width() / (double) image.height();
        List<Projection> out = new ArrayList<>();

        for (int v = 0; v < sampleHeight; v++) {
            double v0 = v / (double) sampleHeight;
            double v1 = (v + 1.0) / sampleHeight;
            for (int u = 0; u < sampleWidth; u++) {
                double u0 = u / (double) sampleWidth;
                double u1 = (u + 1.0) / sampleWidth;

                int argb = image.averageRegion(u0, v0, u1, v1);
                if (options.skipTransparent() && Rgb.alpha(argb) < 8) {
                    continue;
                }

                double cu = (u + 0.5) / sampleWidth;
                double cv = (v + 0.5) / sampleHeight;
                Vec3 dir = spec.direction(cu, cv, aspect);

                SurfaceHit hit = surface.cast(spec.pos(), dir, spec.farDistance());
                if (hit == null) {
                    continue;
                }
                if (hit.distance() < spec.nearDistance() || hit.distance() > spec.farDistance()) {
                    continue;
                }
                Vec3 normal = hit.normal().normalize();
                if (options.cullBackFaces() && normal.dot(dir) > -1.0e-6) {
                    continue;
                }
                out.add(new Projection(u, v, hit.point(), normal, argb, hit.distance(), hit.label(),
                        hit.blockX(), hit.blockY(), hit.blockZ()));
            }
        }
        return out;
    }

    public static List<Projection> project(ProjectorSpec spec, ImageData image, Surface surface, Options options) {
        int w = Math.min(256, image.width());
        int h = Math.min(256, image.height());
        return project(spec, image, surface, w, h, options);
    }
}
