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
                ? String.format(Locale.ROOT, "计算中 %.0f%%", session.buildProgress() * 100.0)
                : "空闲";
        String shownMode = session.resultBlockMode() ? ProjectorConfig.MODE_BLOCK : ProjectorConfig.MODE_RAW;
        String modeInfo = cfg.mode.equalsIgnoreCase(shownMode)
                ? cfg.mode
                : cfg.mode + "（显示 " + shownMode + "）";
        String pending = session.isPendingBuild() ? " | 待构建" : "";
        source.sendFeedback(Component.literal(String.format(Locale.ROOT,
                "幻灯机 %s | 模式 %s | 自动构建 %s | 图片 %s (%s)%s | %s",
                cfg.enabled ? "开" : "关", modeInfo,
                cfg.autoBuildOnChange ? "开" : "关", cfg.image,
                session.imageSource().isEmpty() ? "未载入" : session.imageSource(), pending, state)));
        source.sendFeedback(Component.literal(String.format(Locale.ROOT,
                "机位 (%.1f, %.1f, %.1f) yaw %.1f pitch %.1f roll %.1f | FOV %.1f | 距离 %.1f~%.1f | 采样 %dx%d",
                cfg.x, cfg.y, cfg.z, cfg.yaw, cfg.pitch, cfg.roll,
                cfg.fov, cfg.near, cfg.far, cfg.sampleWidth, cfg.sampleHeight)));
        source.sendFeedback(Component.literal(String.format(Locale.ROOT,
                "面片 %d | 提交 %d (顶点 %d) | 边长 %.2f | 上限 %d | 构建 %d ms | 提交耗时 %.2f ms | 帧 %.1f ms (%.0f fps) | 桶 %d/%d 扫描 %d",
                session.quadCount(), session.submittedQuads(), session.submittedQuads() * 4L,
                cfg.quadEdge, cfg.maxQuads, session.lastBuildMillis(),
                session.renderNanos() / 1.0e6, session.frameMillis(),
                1000.0 / Math.max(0.1, session.frameMillis()),
                session.cellsVisible(), session.grid().occupiedCount(), session.scannedQuads())));
        if (!session.lastError().isEmpty()) {
            source.sendError(Component.literal(session.lastError()));
        }
        return 1;
    }

    private static int toggle(FabricClientCommandSource source, boolean enabled) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().enabled = enabled;
        session.config().save();
        source.sendFeedback(Component.literal("幻灯机已" + (enabled ? "开启" : "关闭")));
        return 1;
    }

    private static int buildNow(FabricClientCommandSource source) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        if (session.imageSource().isEmpty()) {
            source.sendError(Component.literal(session.lastError().isEmpty()
                    ? "还没有可用的图片；先用 /projector images 查看放图目录"
                    : session.lastError()));
            return 0;
        }
        session.rebuild(SlideProjectorClient.client());
        if (session.isBuilding()) {
            source.sendFeedback(Component.literal("已开始构建（/projector status 看进度）"));
        } else {
            source.sendError(Component.literal("当前无法开始构建（玩家或世界未就绪）"));
        }
        return 1;
    }

    private static int autoBuild(FabricClientCommandSource source, boolean on) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().autoBuildOnChange = on;
        session.config().save();
        String pending = session.isPendingBuild() ? "（当前有未构建的变更，可执行 /projector build）" : "";
        source.sendFeedback(Component.literal("参数更新后自动构建 = " + (on ? "开" : "关") + pending));
        return 1;
    }

    private static int images(FabricClientCommandSource source) {
        ProjectorConfig.ensureDirs();
        StringBuilder sb = new StringBuilder("把图片（PNG/JPG/JPEG）放进这个目录：\n  ")
                .append(ProjectorConfig.imagesDir());

        var available = ProjectorSession.availableImages();
        var names = new TreeSet<String>();
        names.addAll(available.keySet());
        names.addAll(ProjectorConfig.builtinImageNames());
        if (names.isEmpty()) {
            sb.append("\n\n还没找到任何图片。");
        } else {
            sb.append("\n\n可用图片 ").append(names.size()).append(" 个（用 /projector image <名字> 切换）：");
            int shown = 0;
            for (String name : names) {
                if (shown++ >= 15) {
                    sb.append("\n  …");
                    break;
                }
                sb.append("\n  ").append(name);
                if (!available.containsKey(name)) {
                    sb.append("（内置）");
                }
            }
        }
        source.sendFeedback(Component.literal(sb.toString()));
        return 1;
    }

    private static int probe(FabricClientCommandSource source) {
        LocalPlayer player = source.getPlayer();
        if (player == null || player.level() == null) {
            source.sendError(Component.literal("只能在游戏内使用"));
            return 0;
        }
        ProjectorSession session = SlideProjectorClient.SESSION;
        var spec = session.spec();
        ClientSurface surface = new ClientSurface(player.level(), player);

        source.sendFeedback(Component.literal("面片集合: " + session.quadCount()
                + " | 图片: " + session.imageSource()));

        double[][] offsets = {{0, 0}, {-0.15, 0}, {0.15, 0}, {0, -0.15}, {0, 0.15}};
        double nearD = Math.max(0.0, spec.nearDistance());
        for (double[] off : offsets) {
            var dir = spec.direction(0.5 + off[0], 0.5 + off[1], 1.0);
            var start = nearD > 0.0 ? spec.pos().add(dir.mul(nearD)) : spec.pos();
            SurfaceHit hit = surface.cast(start, dir, spec.farDistance() - nearD);
            if (hit == null) {
                source.sendFeedback(Component.literal(String.format(Locale.ROOT,
                        "  (%.2f,%.2f) → 没打到东西", off[0], off[1])));
                continue;
            }
            double dot = hit.normal().normalize().dot(dir);
            source.sendFeedback(Component.literal(String.format(Locale.ROOT,
                    "  (%.2f,%.2f) → %s @ (%d,%d,%d) 法线(%d,%d,%d) 距离 %.2f 夹角cos=%.3f",
                    off[0], off[1], hit.label(), hit.blockX(), hit.blockY(), hit.blockZ(),
                    (int) hit.normal().x(), (int) hit.normal().y(), (int) hit.normal().z(),
                    hit.distance() + nearD, dot)));
        }
        return 1;
    }

    private static int mode(FabricClientCommandSource source, boolean block) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().mode = block ? ProjectorConfig.MODE_BLOCK : ProjectorConfig.MODE_RAW;
        afterChange(source, session, block
                ? "投影模式 = block（一个方块面一个面片）"
                : "投影模式 = raw（每条射线一个面片，亚格精度，可用 edge 调尺寸）");
        return 1;
    }

    private static int budget(FabricClientCommandSource source, double ms) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().maxMillisPerTick = ms;
        session.config().save();
        source.sendFeedback(Component.literal(String.format(Locale.ROOT,
                "每 tick 预算 = %.2f ms（目标约 %.0f FPS）", ms,
                1000.0 / Math.max(0.2, ms))));
        return 1;
    }

    private static int minPx(FabricClientCommandSource source, double px) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().minQuadPixels = px;
        session.config().save();
        source.sendFeedback(Component.literal("最小面片像素 = " + px + (px <= 0 ? "（不剔除）" : "")));
        return 1;
    }

    private static int edge(FabricClientCommandSource source, double blocks) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().quadEdge = blocks;
        afterChange(source, session, "面片边长 = " + blocks + " 格");
        return 1;
    }

    private static int cap(FabricClientCommandSource source, int n) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().maxQuads = n;
        afterChange(source, session, "面片上限 = " + n);
        return 1;
    }

    private static int offset(FabricClientCommandSource source, double blocks) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().quadOffset = blocks;
        afterChange(source, session, "面片外偏移 = " + blocks + " 格");
        return 1;
    }

    private static int gizmo(FabricClientCommandSource source, boolean on) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().showGizmo = on;
        session.config().save();
        source.sendFeedback(Component.literal("机位指示器 = " + (on ? "开" : "关")
                + "（玩家距机位 " + (int) session.config().gizmoShowRange + " 格内显示）"));
        return 1;
    }

    private static int image(FabricClientCommandSource source, String name) {
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().image = name;
        session.config().save();
        if (session.reloadImage()) {
            afterChange(source, session, "图片已切换为 " + name);
        } else {
            source.sendError(Component.literal(session.lastError()));
        }
        return 1;
    }

    private static int here(FabricClientCommandSource source) {
        LocalPlayer player = source.getPlayer();
        if (player == null) {
            source.sendError(Component.literal("只能在游戏内使用"));
            return 0;
        }
        ProjectorSession session = SlideProjectorClient.SESSION;
        session.config().x = player.getX();
        session.config().y = player.getEyeY();
        session.config().z = player.getZ();
        session.config().yaw = player.getYRot();
        session.config().pitch = player.getXRot();
        afterChange(source, session, String.format(Locale.ROOT,
                "机位对齐到玩家眼睛：(%.1f, %.1f, %.1f)，朝向 yaw %.1f / pitch %.1f（roll 不变）",
                session.config().x, session.config().y, session.config().z,
                session.config().yaw, session.config().pitch));
        return 1;
    }

    private static int gotoProjector(FabricClientCommandSource source) {
        LocalPlayer player = source.getPlayer();
        if (player == null || player.connection == null) {
            source.sendError(Component.literal("只能在游戏内使用"));
            return 0;
        }
        ProjectorConfig cfg = SlideProjectorClient.SESSION.config();
        String command = String.format(Locale.ROOT, "tp %.3f %.3f %.3f", cfg.x, cfg.y, cfg.z);
        player.connection.sendCommand(command);
        source.sendFeedback(Component.literal("已发送传送请求 → 机位 ("
                + String.format(Locale.ROOT, "%.2f, %.2f, %.2f", cfg.x, cfg.y, cfg.z)
                + ")。若没有反应，说明当前没有 OP / 作弊权限。"));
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
            source.sendError(Component.literal("far 必须大于 near"));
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

    private static void afterChange(FabricClientCommandSource source, ProjectorSession session, String message) {
        session.config().save();
        session.markDirty();
        if (session.config().autoBuildOnChange) {
            session.rebuild(SlideProjectorClient.client());
            if (session.isBuilding()) {
                source.sendFeedback(Component.literal(message + "（已自动开始构建）"));
                return;
            }
        }
        source.sendFeedback(Component.literal(message + "（未构建：/projector build）"));
    }

    private static int applyAndReport(FabricClientCommandSource source, ProjectorSession session) {
        afterChange(source, session, "参数已更新");
        return 1;
    }
}
