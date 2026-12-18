package dev.lantern.projector.mc;

import dev.lantern.projector.core.Surface;
import dev.lantern.projector.core.SurfaceHit;
import dev.lantern.projector.core.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class ClientSurface implements Surface {

    private final Level level;
    private final net.minecraft.world.entity.Entity source;

    public String lastShape = "none";

    public ClientSurface(Level level, net.minecraft.world.entity.Entity source) {
        this.level = level;
        this.source = source;
    }

    @Override
    public SurfaceHit cast(Vec3 origin, Vec3 direction, double maxDistance) {
        return cast(origin.x(), origin.y(), origin.z(),
                direction.x(), direction.y(), direction.z(), maxDistance);
    }

    @Override
    public SurfaceHit cast(double ox, double oy, double oz,
                           double dx, double dy, double dz,
                           double maxDistance) {
        double[] span = loadedSpan(ox, oy, oz, dx, dy, dz, maxDistance);
        if (span == null) {
            lastShape = "unloaded";
            return null;
        }

        double ax = ox + dx * span[0];
        double ay = oy + dy * span[0];
        double az = oz + dz * span[0];
        double bx = ox + dx * span[1];
        double by = oy + dy * span[1];
        double bz = oz + dz * span[1];

        net.minecraft.world.phys.Vec3 a = new net.minecraft.world.phys.Vec3(ax, ay, az);
        net.minecraft.world.phys.Vec3 b = new net.minecraft.world.phys.Vec3(bx, by, bz);

        BlockHitResult hit = level.clip(new ClipContext(
                a, b,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                source));
        lastShape = "outline";
        if (hit.getType() != HitResult.Type.BLOCK) {
            lastShape = "collider";
            hit = level.clip(new ClipContext(
                    a, b,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    source));
        }

        if (hit.getType() != HitResult.Type.BLOCK) {
            lastShape = "collider";
            return null;
        }
        net.minecraft.world.phys.Vec3 pos = hit.getLocation();
        BlockState state = level.getBlockState(hit.getBlockPos());
        double ex = pos.x - ox;
        double ey = pos.y - oy;
        double ez = pos.z - oz;
        double distance = Math.sqrt(ex * ex + ey * ey + ez * ez);
        var dir = hit.getDirection();
        Vec3 normal = new Vec3(dir.getStepX(), dir.getStepY(), dir.getStepZ());
        String label = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        var bp = hit.getBlockPos();
        return new SurfaceHit(new Vec3(pos.x, pos.y, pos.z), normal, distance, label,
                bp.getX(), bp.getY(), bp.getZ());
    }

    private double[] loadedSpan(double ox, double oy, double oz,
                                double dx, double dy, double dz,
                                double maxDistance) {
        Minecraft mc = Minecraft.getInstance();
        int r = mc.options.getEffectiveRenderDistance();
        if (r <= 0) {
            return null;
        }
        int pcx = (int) Math.floor(source.getX() / 16.0);
        int pcz = (int) Math.floor(source.getZ() / 16.0);

        double minX = (pcx - r) * 16.0;
        double maxX = (pcx + r + 1) * 16.0;
        double minZ = (pcz - r) * 16.0;
        double maxZ = (pcz + r + 1) * 16.0;

        double tIn = 0.0;
        double tOut = maxDistance;

        if (Math.abs(dx) < 1.0e-9) {
            if (ox < minX || ox > maxX) {
                return null;
            }
        } else {
            double t1 = (minX - ox) / dx;
            double t2 = (maxX - ox) / dx;
            if (t1 > t2) {
                double tmp = t1;
                t1 = t2;
                t2 = tmp;
            }
            tIn = Math.max(tIn, t1);
            tOut = Math.min(tOut, t2);
        }

        if (Math.abs(dz) < 1.0e-9) {
            if (oz < minZ || oz > maxZ) {
                return null;
            }
        } else {
            double t1 = (minZ - oz) / dz;
            double t2 = (maxZ - oz) / dz;
            if (t1 > t2) {
                double tmp = t1;
                t1 = t2;
                t2 = tmp;
            }
            tIn = Math.max(tIn, t1);
            tOut = Math.min(tOut, t2);
        }

        if (tIn >= tOut || tOut <= 0.0) {
            return null;
        }
        return new double[] {Math.max(0.0, tIn), tOut};
    }
}
