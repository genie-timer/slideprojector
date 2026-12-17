package dev.lantern.projector.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lantern.projector.core.Quad;
import dev.lantern.projector.core.QuadBuffer;
import dev.lantern.projector.core.QuadGrid;
import dev.lantern.projector.core.Rgb;
import dev.lantern.projector.core.Vec3;
import dev.lantern.projector.core.ViewFrustum;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import java.util.List;

import java.util.List;

public final class ProjectorRenderer {

    private ProjectorRenderer() {
    }

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            ProjectorSession session = SlideProjectorClient.SESSION;
            if (session == null || !session.config().enabled) {
                return;
            }
            Minecraft client = Minecraft.getInstance();
            if (client.player == null) {
                return;
            }

            net.minecraft.world.phys.Vec3 cameraPos = client.gameRenderer.mainCamera().position();
            Vec3 camPos = new Vec3(cameraPos.x, cameraPos.y, cameraPos.z);

            renderQuads(context, session, client, camPos);
            renderGizmo(context, session, client, camPos);
        });
    }


    private static void renderQuads(LevelRenderContext context, ProjectorSession session,
                                    Minecraft client, Vec3 camPos) {
        if (session.resultBlockMode()) {
            renderBlockQuads(context, session, client, camPos);
        } else {
            renderFlatQuads(context, session, client, camPos);
        }
    }

    private static void renderBlockQuads(LevelRenderContext context, ProjectorSession session,
                                         Minecraft client, Vec3 camPos) {
        List<Quad> quads = session.quadList();
        if (quads.isEmpty()) {
            return;
        }

        float camYaw = client.gameRenderer.mainCamera().yRot();
        float camPitch = client.gameRenderer.mainCamera().xRot();
        int width = client.getWindow().getWidth();
        int height = client.getWindow().getHeight();
        double aspect = width / (double) Math.max(1, height);

        double tanV = Math.tan(Math.toRadians(client.options.fov().get()) * 0.5);
        double fovHorizontal = Math.toDegrees(2.0 * Math.atan(tanV * aspect));

        double yaw = Math.toRadians(camYaw);
        double pitch = Math.toRadians(camPitch);
        double cp = Math.cos(pitch);
        Vec3 forward = new Vec3(-Math.sin(yaw) * cp, -Math.sin(pitch), Math.cos(yaw) * cp).normalize();

        ViewFrustum frustum = new ViewFrustum(camPos, forward, Vec3.UP,
                fovHorizontal * 1.15, aspect, 0.1,
                Math.max(512.0, session.config().far + 64.0));
        double pixelsPerBlockAtOne = height / (2.0 * tanV);
        double minPixels = Math.max(0.0, session.config().minQuadPixels);
        boolean cull = session.config().cull;

        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        context.submitNodeCollector().submitCustomGeometry(
                poseStack,
                RenderTypes.debugQuads(),
                (pose, vertexConsumer) -> {
                    int submitted = 0;
                    for (Quad quad : quads) {
                        Vec3 center = quad.center();
                        double dx = center.x() - camPos.x();
                        double dy = center.y() - camPos.y();
                        double dz = center.z() - camPos.z();
                        double radius = quad.halfWidth() * 1.4143 + 0.05;
                        if (cull && !frustum.visible(center.x(), center.y(), center.z(), radius)) {
                            continue;
                        }
                        if (minPixels > 0.0) {
                            double distSq = dx * dx + dy * dy + dz * dz;
                            double pixels = quad.halfWidth() * 2.0 * pixelsPerBlockAtOne
                                    / Math.sqrt(Math.max(1.0e-6, distSq));
                            if (pixels < minPixels) {
                                continue;
                            }
                        }
                        emitQuadObject(vertexConsumer, pose, quad, camPos);
                        submitted++;
                    }
                    session.setSubmitted(submitted);
                    session.setCellStats(0, quads.size());
                });
        poseStack.popPose();
    }

    private static void emitQuadObject(VertexConsumer out, PoseStack.Pose pose, Quad quad, Vec3 camera) {
        double cx = quad.center().x() - camera.x();
        double cy = quad.center().y() - camera.y();
        double cz = quad.center().z() - camera.z();
        double tx = quad.tangent().x() * quad.halfWidth();
        double ty = quad.tangent().y() * quad.halfWidth();
        double tz = quad.tangent().z() * quad.halfWidth();
        double bx = quad.bitangent().x() * quad.halfHeight();
        double by = quad.bitangent().y() * quad.halfHeight();
        double bz = quad.bitangent().z() * quad.halfHeight();

        int argb = Rgb.opaque(quad.argb());
        int r = Rgb.red(argb);
        int g = Rgb.green(argb);
        int bl = Rgb.blue(argb);

        out.addVertex(pose, (float) (cx - tx - bx), (float) (cy - ty - by), (float) (cz - tz - bz))
                .setColor(r, g, bl, 255);
        out.addVertex(pose, (float) (cx + tx - bx), (float) (cy + ty - by), (float) (cz + tz - bz))
                .setColor(r, g, bl, 255);
        out.addVertex(pose, (float) (cx + tx + bx), (float) (cy + ty + by), (float) (cz + tz + bz))
                .setColor(r, g, bl, 255);
        out.addVertex(pose, (float) (cx - tx + bx), (float) (cy - ty + by), (float) (cz - tz + bz))
                .setColor(r, g, bl, 255);
    }

    private static void renderFlatQuads(LevelRenderContext context, ProjectorSession session,
                                        Minecraft client, Vec3 camPos) {
        QuadBuffer buffer = session.quads();
        int quadCount = buffer.count();
        if (quadCount == 0) {
            return;
        }
        float[] geo = buffer.geometry();
        int[] colors = buffer.colors();
        float half = buffer.halfEdge();
        float camX = (float) camPos.x();
        float camY = (float) camPos.y();
        float camZ = (float) camPos.z();

        float camYaw = client.gameRenderer.mainCamera().yRot();
        float camPitch = client.gameRenderer.mainCamera().xRot();
        int width = client.getWindow().getWidth();
        int height = client.getWindow().getHeight();
        double aspect = width / (double) Math.max(1, height);

        double fovVertical = client.options.fov().get();
        double tanV = Math.tan(Math.toRadians(fovVertical) * 0.5);
        double fovHorizontal = Math.toDegrees(2.0 * Math.atan(tanV * aspect));

        double yaw = Math.toRadians(camYaw);
        double pitch = Math.toRadians(camPitch);
        double cp = Math.cos(pitch);
        Vec3 forward = new Vec3(-Math.sin(yaw) * cp, -Math.sin(pitch), Math.cos(yaw) * cp).normalize();

        ViewFrustum frustum = new ViewFrustum(camPos, forward, Vec3.UP,
                fovHorizontal * 1.15, aspect, 0.1,
                Math.max(512.0, session.config().far + 64.0));
        double pixelsPerBlockAtOne = height / (2.0 * tanV);
        double minPixels = Math.max(0.0, session.config().minQuadPixels);
        boolean cull = session.config().cull;

        session.tickFrame();
        long t0 = System.nanoTime();
        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        QuadGrid grid = session.grid();
        double quadRadius = half * 1.4143 + 0.05;
        context.submitNodeCollector().submitCustomGeometry(
                poseStack,
                RenderTypes.debugQuads(),
                (pose, vertexConsumer) -> {
                    int stride = QuadBuffer.STRIDE;
                    int submitted = 0;
                    int scanned = 0;
                    int visibleCells = 0;

                    if (grid != null && grid.isIndexed() && grid.occupiedCount() > 0) {
                        int[] cells = grid.occupiedCells();
                        int cellCount = grid.occupiedCount();
                        for (int ci = 0; ci < cellCount; ci++) {
                            int cell = cells[ci];
                            if (!frustum.visible(grid.centerX(cell), grid.centerY(cell),
                                    grid.centerZ(cell), grid.cellRadius())) {
                                continue;
                            }
                            visibleCells++;
                            int from = grid.cellStart(ci) * stride;
                            int to = grid.cellEnd(ci) * stride;
                            for (int o = from; o < to; o += stride) {
                                scanned++;
                                float cx = geo[o];
                                float cy = geo[o + 1];
                                float cz = geo[o + 2];
                                float hq = geo[o + 9];
                                float dx = cx - camX;
                                float dy = cy - camY;
                                float dz = cz - camZ;
                                if (cull && !frustum.visible(cx, cy, cz, hq * 1.4143 + 0.05)) {
                                    continue;
                                }
                                if (minPixels > 0.0
                                        && hq * 2.0 * pixelsPerBlockAtOne
                                        / Math.sqrt(Math.max(1.0e-6,
                                        (double) dx * dx + (double) dy * dy + (double) dz * dz))
                                        < minPixels) {
                                    continue;
                                }
                                emitQuadFlat(vertexConsumer, pose, geo, o, hq, dx, dy, dz,
                                        colors[o / stride]);
                                submitted++;
                            }
                        }
                    } else {
                        for (int i = 0; i < quadCount; i++) {
                            int o = i * stride;
                            float cx = geo[o];
                            float cy = geo[o + 1];
                            float cz = geo[o + 2];
                            float hq = geo[o + 9];
                            float dx = cx - camX;
                            float dy = cy - camY;
                            float dz = cz - camZ;
                            scanned++;
                            if (cull && !frustum.visible(cx, cy, cz, hq * 1.4143 + 0.05)) {
                                continue;
                            }
                            if (minPixels > 0.0) {
                                double distSq = (double) dx * dx + (double) dy * dy + (double) dz * dz;
                                double pixels = hq * 2.0 * pixelsPerBlockAtOne
                                        / Math.sqrt(Math.max(1.0e-6, distSq));
                                if (pixels < minPixels) {
                                    continue;
                                }
                            }
                            emitQuadFlat(vertexConsumer, pose, geo, o, hq, dx, dy, dz, colors[i]);
                            submitted++;
                        }
                    }
                    session.setSubmitted(submitted);
                    session.setCellStats(visibleCells, scanned);
                });
        poseStack.popPose();
        session.setRenderNanos(System.nanoTime() - t0);
    }

    private static void emitQuadFlat(VertexConsumer out, PoseStack.Pose pose, float[] geo, int o,
                                     float half, float dx, float dy, float dz, int argb) {
        float tx = geo[o + 3] * half;
        float ty = geo[o + 4] * half;
        float tz = geo[o + 5] * half;
        float bx = geo[o + 6] * half;
        float by = geo[o + 7] * half;
        float bz = geo[o + 8] * half;

        int r = Rgb.red(argb);
        int g = Rgb.green(argb);
        int b = Rgb.blue(argb);

        out.addVertex(pose, dx - tx - bx, dy - ty - by, dz - tz - bz).setColor(r, g, b, 255);
        out.addVertex(pose, dx + tx - bx, dy + ty - by, dz + tz - bz).setColor(r, g, b, 255);
        out.addVertex(pose, dx + tx + bx, dy + ty + by, dz + tz + bz).setColor(r, g, b, 255);
        out.addVertex(pose, dx - tx + bx, dy - ty + by, dz - tz + bz).setColor(r, g, b, 255);
    }


    private static void renderGizmo(LevelRenderContext context, ProjectorSession session,
                                    Minecraft client, Vec3 camPos) {
        ProjectorConfig cfg = session.config();
        if (!cfg.showGizmo) {
            return;
        }
        Vec3 origin = session.spec().pos();
        Vec3 player = new Vec3(client.player.getX(), client.player.getEyeY(), client.player.getZ());
        if (player.sub(origin).length() > Math.max(1.0, cfg.gizmoShowRange)) {
            return;
        }

        Vec3 forward = session.spec().forward();
        double length = Math.max(0.0,
                (session.spec().nearDistance() + session.spec().farDistance()) * 0.5);
        Vec3 end = origin.add(forward.mul(length));

        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        context.submitNodeCollector().submitCustomGeometry(
                poseStack,
                RenderTypes.debugQuads(),
                (pose, out) -> {
                    if (camPos.sub(origin).length() > 0.75) {
                        cube(out, pose, origin, 0.09, 0x00E5FF, camPos);
                    }
                    if (distanceToSegment(camPos, origin, end) > 0.45) {
                        ribbon(out, pose, origin, end, 0.035, 0x66E0FF, camPos, forward);
                    }
                    if (camPos.sub(end).length() > 0.6) {
                        cube(out, pose, end, 0.05, 0xFFD24A, camPos);
                    }
                });
        poseStack.popPose();
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.sub(a);
        double lenSq = ab.lengthSqr();
        if (lenSq < 1.0e-9) {
            return p.sub(a).length();
        }
        double t = p.sub(a).dot(ab) / lenSq;
        t = Math.max(0.0, Math.min(1.0, t));
        return p.sub(a.add(ab.mul(t))).length();
    }

    private static void cube(VertexConsumer out, PoseStack.Pose pose, Vec3 c, double r,
                             int rgb, Vec3 camera) {
        int cr = (rgb >> 16) & 0xFF;
        int cg = (rgb >> 8) & 0xFF;
        int cb = rgb & 0xFF;

        Vec3 x0 = new Vec3(c.x() - r, c.y() - r, c.z() - r);
        Vec3 x1 = new Vec3(c.x() + r, c.y() + r, c.z() + r);

        face(out, pose, new Vec3(x1.x(), x0.y(), x0.z()), new Vec3(x1.x(), x1.y(), x0.z()),
                new Vec3(x1.x(), x1.y(), x1.z()), new Vec3(x1.x(), x0.y(), x1.z()), camera, cr, cg, cb);
        face(out, pose, new Vec3(x0.x(), x0.y(), x0.z()), new Vec3(x0.x(), x1.y(), x0.z()),
                new Vec3(x0.x(), x1.y(), x1.z()), new Vec3(x0.x(), x0.y(), x1.z()), camera, cr, cg, cb);
        face(out, pose, new Vec3(x0.x(), x1.y(), x0.z()), new Vec3(x1.x(), x1.y(), x0.z()),
                new Vec3(x1.x(), x1.y(), x1.z()), new Vec3(x0.x(), x1.y(), x1.z()), camera, cr, cg, cb);
        face(out, pose, new Vec3(x0.x(), x0.y(), x0.z()), new Vec3(x1.x(), x0.y(), x0.z()),
                new Vec3(x1.x(), x0.y(), x1.z()), new Vec3(x0.x(), x0.y(), x1.z()), camera, cr, cg, cb);
        face(out, pose, new Vec3(x0.x(), x0.y(), x1.z()), new Vec3(x1.x(), x0.y(), x1.z()),
                new Vec3(x1.x(), x1.y(), x1.z()), new Vec3(x0.x(), x1.y(), x1.z()), camera, cr, cg, cb);
        face(out, pose, new Vec3(x0.x(), x0.y(), x0.z()), new Vec3(x1.x(), x0.y(), x0.z()),
                new Vec3(x1.x(), x1.y(), x0.z()), new Vec3(x0.x(), x1.y(), x0.z()), camera, cr, cg, cb);
    }

    private static void face(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             Vec3 camera, int r, int g, int bl) {
        vertex(out, pose, a, camera, r, g, bl);
        vertex(out, pose, b, camera, r, g, bl);
        vertex(out, pose, c, camera, r, g, bl);
        vertex(out, pose, d, camera, r, g, bl);
    }

    private static void ribbon(VertexConsumer out, PoseStack.Pose pose, Vec3 from, Vec3 to, double width,
                               int rgb, Vec3 camera, Vec3 dir) {
        Vec3 up = Math.abs(dir.y()) > 0.95 ? new Vec3(1, 0, 0) : Vec3.UP;
        Vec3 u = dir.cross(up).normalize().mul(width);
        Vec3 v = dir.cross(u.normalize()).normalize().mul(width);

        quadOneSide(out, pose, from.sub(u), to.sub(u), to.add(u), from.add(u), camera, rgb);
        quadOneSide(out, pose, from.sub(v), to.sub(v), to.add(v), from.add(v), camera, rgb);
    }

    private static void quadOneSide(VertexConsumer out, PoseStack.Pose pose,
                                    Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 camera, int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int bl = rgb & 0xFF;
        vertex(out, pose, a, camera, r, g, bl);
        vertex(out, pose, b, camera, r, g, bl);
        vertex(out, pose, c, camera, r, g, bl);
        vertex(out, pose, d, camera, r, g, bl);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, Vec3 camera,
                               int r, int g, int b) {
        out.addVertex(pose,
                        (float) (p.x() - camera.x()),
                        (float) (p.y() - camera.y()),
                        (float) (p.z() - camera.z()))
                .setColor(r, g, b, 255);
    }
}
