package dev.lantern.projector.mc;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.lantern.projector.core.SurfaceHit;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.TreeSet;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class ProjectorCommands {

    private ProjectorCommands() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(literal("projector")
                .executes(ctx -> status(ctx.getSource()))
                .then(literal("status").executes(ctx -> status(ctx.getSource())))
                .then(literal("help")
                        .executes(ctx -> ProjectorHelp.print(ctx.getSource(), null))
                        .then(argument("topic", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    ProjectorHelp.suggest(builder);
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> ProjectorHelp.print(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "topic")))))
                .then(literal("on").executes(ctx -> toggle(ctx.getSource(), true)))
                .then(literal("off").executes(ctx -> toggle(ctx.getSource(), false)))
                .then(literal("build")
                        .executes(ctx -> buildNow(ctx.getSource())))
                .then(literal("autobuild")
                        .then(literal("on").executes(ctx -> autoBuild(ctx.getSource(), true)))
                        .then(literal("off").executes(ctx -> autoBuild(ctx.getSource(), false))))
                .then(literal("images").executes(ctx -> images(ctx.getSource())))
                .then(literal("image")
                        .executes(ctx -> images(ctx.getSource()))
                        .then(argument("name", StringArgumentType.word())
                                .executes(ctx -> image(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(literal("probe").executes(ctx -> probe(ctx.getSource())))
                .then(literal("here").executes(ctx -> here(ctx.getSource())))
                .then(literal("goto").executes(ctx -> gotoProjector(ctx.getSource())))
                .then(literal("pos")
                        .then(argument("x", DoubleArgumentType.doubleArg())
                                .then(argument("y", DoubleArgumentType.doubleArg())
                                        .then(argument("z", DoubleArgumentType.doubleArg())
                                                .executes(ctx -> pos(ctx.getSource(),
                                                        DoubleArgumentType.getDouble(ctx, "x"),
                                                        DoubleArgumentType.getDouble(ctx, "y"),
                                                        DoubleArgumentType.getDouble(ctx, "z")))))))
                .then(literal("rot")
                        .then(argument("yaw", DoubleArgumentType.doubleArg(-360, 360))
                                .then(argument("pitch", DoubleArgumentType.doubleArg(-90, 90))
                                        .executes(ctx -> rot(ctx.getSource(),
                                                DoubleArgumentType.getDouble(ctx, "yaw"),
                                                DoubleArgumentType.getDouble(ctx, "pitch"),
                                                SlideProjectorClient.SESSION.config().roll))
                                        .then(argument("roll", DoubleArgumentType.doubleArg(-180, 180))
                                                .executes(ctx -> rot(ctx.getSource(),
                                                        DoubleArgumentType.getDouble(ctx, "yaw"),
                                                        DoubleArgumentType.getDouble(ctx, "pitch"),
                                                        DoubleArgumentType.getDouble(ctx, "roll")))))))
                .then(literal("fov")
                        .then(argument("degrees", DoubleArgumentType.doubleArg(1, 179))
                                .executes(ctx -> fov(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "degrees")))))
                .then(literal("range")
                        .then(argument("near", DoubleArgumentType.doubleArg(0, 4096))
                                .then(argument("far", DoubleArgumentType.doubleArg(0, 4096))
                                        .executes(ctx -> range(ctx.getSource(),
                                                DoubleArgumentType.getDouble(ctx, "near"),
                                                DoubleArgumentType.getDouble(ctx, "far"))))))
                .then(literal("res")
                        .then(argument("width", IntegerArgumentType.integer(1, 4096))
                                .then(argument("height", IntegerArgumentType.integer(1, 4096))
                                        .executes(ctx -> res(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "width"),
                                                IntegerArgumentType.getInteger(ctx, "height"))))))
                .then(literal("budget")
                        .then(argument("ms", DoubleArgumentType.doubleArg(0.2, 500))
                                .executes(ctx -> budget(ctx.getSource(),
                                        DoubleArgumentType.getDouble(ctx, "ms")))))
                .then(literal("minpx")
                        .then(argument("px", DoubleArgumentType.doubleArg(0, 16))
                                .executes(ctx -> minPx(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "px")))))
                .then(literal("edge")
                        .then(argument("blocks", DoubleArgumentType.doubleArg(0.01, 1.0))
                                .executes(ctx -> edge(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "blocks")))))
                .then(literal("cap")
                        .then(argument("n", IntegerArgumentType.integer(1000, 5000000))
                                .executes(ctx -> cap(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "n")))))
                .then(literal("offset")
                        .then(argument("blocks", DoubleArgumentType.doubleArg(0.001, 0.5))
                                .executes(ctx -> offset(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "blocks")))))
                .then(literal("gizmo")
                        .then(literal("on").executes(ctx -> gizmo(ctx.getSource(), true)))
                        .then(literal("off").executes(ctx -> gizmo(ctx.getSource(), false))))
                .then(literal("mode")
                        .then(literal("block").executes(ctx -> mode(ctx.getSource(), true)))
                        .then(literal("raw").executes(ctx -> mode(ctx.getSource(), false))))
        );
    }

    private static int status(FabricClientCommandSource source) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        ProjectorConfig cfg = session.config();
        String state = session.isBuilding()
                ? ProjectorText.str("slideprojector.status.building",
                        String.format(Locale.ROOT, "%.0f%%", session.buildProgress() * 100.0))
                : ProjectorText.str("slideprojector.status.idle");
        String shownMode = session.resultBlockMode() ? ProjectorConfig.MODE_BLOCK : ProjectorConfig.MODE_RAW;
        String modeInfo = cfg.mode.equalsIgnoreCase(shownMode)
                ? cfg.mode
                : ProjectorText.str("slideprojector.status.mode_display", cfg.mode, shownMode);
        String pending = session.isPendingBuild() ? ProjectorText.str("slideprojector.status.pending") : "";
        source.sendFeedback(ProjectorText.tr("slideprojector.status.line1",
                onOff(cfg.enabled), modeInfo, onOff(cfg.autoBuildOnChange), cfg.image,
                session.imageSource().isEmpty()
                        ? ProjectorText.str("slideprojector.status.not_loaded")
                        : session.imageSource(),
                pending, state));
        source.sendFeedback(ProjectorText.tr("slideprojector.status.line2",
                fmt1(cfg.x), fmt1(cfg.y), fmt1(cfg.z), fmt1(cfg.yaw), fmt1(cfg.pitch), fmt1(cfg.roll),
                fmt1(cfg.fov), fmt1(cfg.near), fmt1(cfg.far), cfg.sampleWidth, cfg.sampleHeight));
        source.sendFeedback(ProjectorText.tr("slideprojector.status.line3",
                session.quadCount(), session.submittedQuads(), session.submittedQuads() * 4L,
                fmt2(cfg.quadEdge), cfg.maxQuads, session.lastBuildMillis(),
                fmt2(session.renderNanos() / 1.0e6), fmt1(session.frameMillis()),
                String.format(Locale.ROOT, "%.0f", 1000.0 / Math.max(0.1, session.frameMillis())),
                session.cellsVisible(), session.grid().occupiedCount(), session.scannedQuads()));
        if (session.hasError()) {
            source.sendError(session.lastError());
        }
        return 1;
    }

    private static int toggle(FabricClientCommandSource source, boolean enabled) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().enabled = enabled;
        session.config().save();
        source.sendFeedback(ProjectorText.tr(enabled ? "slideprojector.toggle.on" : "slideprojector.toggle.off"));
        return 1;
    }

    private static int buildNow(FabricClientCommandSource source) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        if (session.imageSource().isEmpty()) {
            source.sendError(session.hasError()
                    ? session.lastError()
                    : ProjectorText.tr("slideprojector.build.no_image"));
            return 0;
        }
        session.rebuild(SlideProjectorClient.client());
        if (session.isBuilding()) {
            source.sendFeedback(ProjectorText.tr("slideprojector.build.started"));
        } else {
            source.sendError(ProjectorText.tr("slideprojector.build.unavailable"));
        }
        return 1;
    }

    private static int autoBuild(FabricClientCommandSource source, boolean on) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().autoBuildOnChange = on;
        session.config().save();
        String pending = session.isPendingBuild() ? ProjectorText.str("slideprojector.autobuild.pending") : "";
        source.sendFeedback(ProjectorText.tr("slideprojector.autobuild.feedback", onOff(on), pending));
        return 1;
    }

    private static int images(FabricClientCommandSource source) {
        ProjectorConfig.ensureDirs();
        StringBuilder sb = new StringBuilder(ProjectorText.str("slideprojector.images.header", ProjectorConfig.imagesDir()));

        var available = ProjectorSession.availableImages();
        var names = new TreeSet<String>();
        names.addAll(available.keySet());
        names.addAll(ProjectorConfig.builtinImageNames());
        if (names.isEmpty()) {
            sb.append("\n\n").append(ProjectorText.str("slideprojector.images.none"));
        } else {
            sb.append("\n\n").append(ProjectorText.str("slideprojector.images.available", names.size()));
            int shown = 0;
            for (String name : names) {
                if (shown++ >= 15) {
                    sb.append("\n  …");
                    break;
                }
                sb.append("\n  ").append(name);
                if (!available.containsKey(name)) {
                    sb.append(ProjectorText.str("slideprojector.images.builtin"));
                }
            }
        }
        source.sendFeedback(Component.literal(sb.toString()));
        return 1;
    }

    private static int probe(FabricClientCommandSource source) {
        LocalPlayer player = source.getPlayer();
        if (player == null || player.level() == null) {
            source.sendError(ProjectorText.tr("slideprojector.common.in_game_only"));
            return 0;
        }
        ProjectorSession session = SlideProjectorClient.SESSION;
        var spec = session.spec();
        ClientSurface surface = new ClientSurface(player.level(), player);

        source.sendFeedback(ProjectorText.tr("slideprojector.probe.summary",
                session.quadCount(), session.imageSource()));

        double[][] offsets = {{0, 0}, {-0.15, 0}, {0.15, 0}, {0, -0.15}, {0, 0.15}};
        double nearD = Math.max(0.0, spec.nearDistance());
        for (double[] off : offsets) {
            var dir = spec.direction(0.5 + off[0], 0.5 + off[1], 1.0);
            var start = nearD > 0.0 ? spec.pos().add(dir.mul(nearD)) : spec.pos();
            SurfaceHit hit = surface.cast(start, dir, spec.farDistance() - nearD);
            if (hit == null) {
                source.sendFeedback(ProjectorText.tr("slideprojector.probe.miss",
                        fmt2(off[0]), fmt2(off[1])));
                continue;
            }
            double dot = hit.normal().normalize().dot(dir);
            source.sendFeedback(ProjectorText.tr("slideprojector.probe.hit",
                    fmt2(off[0]), fmt2(off[1]), hit.label(),
                    hit.blockX(), hit.blockY(), hit.blockZ(),
                    (int) hit.normal().x(), (int) hit.normal().y(), (int) hit.normal().z(),
                    fmt2(hit.distance() + nearD), fmt3(dot)));
        }
        return 1;
    }

    private static int mode(FabricClientCommandSource source, boolean block) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().mode = block ? ProjectorConfig.MODE_BLOCK : ProjectorConfig.MODE_RAW;
        afterChange(source, session, ProjectorText.tr(block
                ? "slideprojector.mode.block"
                : "slideprojector.mode.raw"));
        return 1;
    }

    private static int budget(FabricClientCommandSource source, double ms) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().maxMillisPerTick = ms;
        session.config().save();
        source.sendFeedback(ProjectorText.tr("slideprojector.budget.feedback",
                fmt2(ms), String.format(Locale.ROOT, "%.0f", 1000.0 / Math.max(0.2, ms))));
        return 1;
    }

    private static int minPx(FabricClientCommandSource source, double px) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().minQuadPixels = px;
        session.config().save();
        source.sendFeedback(ProjectorText.tr("slideprojector.minpx.feedback", px,
                px <= 0 ? ProjectorText.str("slideprojector.minpx.none") : ""));
        return 1;
    }

    private static int edge(FabricClientCommandSource source, double blocks) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().quadEdge = blocks;
        afterChange(source, session, ProjectorText.tr("slideprojector.edge.feedback", blocks));
        return 1;
    }

    private static int cap(FabricClientCommandSource source, int n) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().maxQuads = n;
        afterChange(source, session, ProjectorText.tr("slideprojector.cap.feedback", n));
        return 1;
    }

    private static int offset(FabricClientCommandSource source, double blocks) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().quadOffset = blocks;
        afterChange(source, session, ProjectorText.tr("slideprojector.offset.feedback", blocks));
        return 1;
    }

    private static int gizmo(FabricClientCommandSource source, boolean on) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().showGizmo = on;
        session.config().save();
        source.sendFeedback(ProjectorText.tr("slideprojector.gizmo.feedback",
                onOff(on), (int) session.config().gizmoShowRange));
        return 1;
    }

    private static int image(FabricClientCommandSource source, String name) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().image = name;
        session.config().save();
        if (session.reloadImage()) {
            afterChange(source, session, ProjectorText.tr("slideprojector.image.switched", name));
        } else {
            source.sendError(session.lastError());
        }
        return 1;
    }

    private static int here(FabricClientCommandSource source) {
        LocalPlayer player = source.getPlayer();
        if (player == null) {
            source.sendError(ProjectorText.tr("slideprojector.common.in_game_only"));
            return 0;
        }
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().x = player.getX();
        session.config().y = player.getEyeY();
        session.config().z = player.getZ();
        session.config().yaw = player.getYRot();
        session.config().pitch = player.getXRot();
        afterChange(source, session, ProjectorText.tr("slideprojector.here.aligned",
                fmt1(session.config().x), fmt1(session.config().y), fmt1(session.config().z),
                fmt1(session.config().yaw), fmt1(session.config().pitch)));
        return 1;
    }

    private static int gotoProjector(FabricClientCommandSource source) {
        LocalPlayer player = source.getPlayer();
        if (player == null || player.connection == null) {
            source.sendError(ProjectorText.tr("slideprojector.common.in_game_only"));
            return 0;
        }
        ProjectorConfig cfg = SlideProjectorClient.SESSION.config();
        String command = String.format(Locale.ROOT, "tp %.3f %.3f %.3f", cfg.x, cfg.y, cfg.z);
        player.connection.sendCommand(command);
        source.sendFeedback(ProjectorText.tr("slideprojector.goto.sent",
                fmt2(cfg.x), fmt2(cfg.y), fmt2(cfg.z)));
        return 1;
    }

    private static int pos(FabricClientCommandSource source, double x, double y, double z) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().x = x;
        session.config().y = y;
        session.config().z = z;
        return applyAndReport(source, session);
    }

    private static int rot(FabricClientCommandSource source, double yaw, double pitch, double roll) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().yaw = yaw;
        session.config().pitch = pitch;
        session.config().roll = roll;
        return applyAndReport(source, session);
    }

    private static int fov(FabricClientCommandSource source, double degrees) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().fov = degrees;
        return applyAndReport(source, session);
    }

    private static int range(FabricClientCommandSource source, double near, double far) {
        if (far <= near) {
            source.sendError(ProjectorText.tr("slideprojector.range.error"));
            return 0;
        }
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().near = near;
        session.config().far = Math.min(ProjectorConfig.MAX_FAR, far);
        return applyAndReport(source, session);
    }

    private static int res(FabricClientCommandSource source, int width, int height) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().sampleWidth = width;
        session.config().sampleHeight = height;
        return applyAndReport(source, session);
    }

    private static void afterChange(FabricClientCommandSource source, ProjectorSession session, Component message) {
        session.config().save();
        session.markDirty();
        if (session.config().autoBuildOnChange) {
            session.rebuild(SlideProjectorClient.client());
            if (session.isBuilding()) {
                source.sendFeedback(Component.empty().append(message)
                        .append(ProjectorText.tr("slideprojector.build.auto_started")));
                return;
            }
        }
        source.sendFeedback(Component.empty().append(message)
                .append(ProjectorText.tr("slideprojector.build.not_built")));
    }

    private static int applyAndReport(FabricClientCommandSource source, ProjectorSession session) {
        afterChange(source, session, ProjectorText.tr("slideprojector.parameter.updated"));
        return 1;
    }

    private static String onOff(boolean on) {
        return ProjectorText.str(on ? "slideprojector.common.on" : "slideprojector.common.off");
    }

    private static String fmt1(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String fmt2(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String fmt3(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }
}
