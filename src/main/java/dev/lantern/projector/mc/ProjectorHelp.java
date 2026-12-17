package dev.lantern.projector.mc;

import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

public final class ProjectorHelp {

    public static final List<String> TOPICS = List.of(
            "overview", "status", "on", "off", "build", "autobuild", "images", "image",
            "probe", "here", "goto", "pos", "rot", "fov", "range", "res",
            "budget", "minpx", "edge", "cap", "offset", "gizmo", "mode",
            "help");

    private ProjectorHelp() {
    }

    public static void suggest(SuggestionsBuilder builder) {
        for (String topic : TOPICS) {
            builder.suggest(topic);
        }
    }

    public static int print(FabricClientCommandSource source, String topic) {
        String key = topic == null || topic.isBlank() ? "overview" : topic.toLowerCase(Locale.ROOT);
        return switch (key) {
            case "overview" -> overview(source);
            case "help" -> detail(source, "help",
                    "语法", "/projector help [命令名]",
                    "作用", "显示总览，或某条命令的完整字段说明",
                    "参数", "命令名（可省略；overview 等同于不带参数）",
                    "提示", "命令名支持 Tab 补全",
                    "示例", "/projector help build");
            case "status" -> detail(source, "status（/projector 不带参数等价）",
                    "语法", "/projector status",
                    "作用", "显示三行状态：开关/模式/自动构建/图片/进度；机位/朝向/FOV/距离/采样；面片/提交/构建耗时/帧率/分桶",
                    "说明", "只读；模式括号显示当前画面实际使用的模式；“待构建”表示有尚未应用的参数改动",
                    "影响", "不构建、不改配置");
            case "on" -> detail(source, "on",
                    "语法", "/projector on",
                    "作用", "显示投影（保留已构建数据）",
                    "说明", "只改显示开关并写配置；不会取消正在进行的构建",
                    "影响", "不重算");
            case "off" -> detail(source, "off",
                    "语法", "/projector off",
                    "作用", "隐藏投影（保留已构建数据）",
                    "说明", "只改显示开关并写配置；不会取消正在进行的构建",
                    "影响", "不重算");
            case "build" -> detail(source, "build",
                    "语法", "/projector build",
                    "作用", "立即开始一次构建；已有进行中的构建会被取消并重新开始",
                    "前提", "图片已成功载入，玩家与世界已就绪；否则报错",
                    "说明", "按 tick 分片、受 budget 预算约束；进度每 10% 在聊天栏显示 10%…100%",
                    "注意", "构建期间继续显示上一份已完成结果；结果只在内存，重启后需重新 build；改方块后需手动 build");
            case "autobuild" -> detail(source, "autobuild",
                    "语法", "/projector autobuild on|off",
                    "作用", "设置参数更新后是否自动构建一次；默认 off",
                    "说明", "只影响之后的参数更新，不会立即构建当前待构建项；开启时改机位/朝向/FOV/range/res/image/mode/edge/cap/offset/here 会立即开始构建",
                    "不触发", "budget、minpx、gizmo、on/off 等只影响显示或下次构建的设置",
                    "关闭时", "参数更新只保存并标记待构建；执行 /projector build 应用");
            case "images" -> detail(source, "image（不带参数）/ images",
                    "语法", "/projector image 或 /projector images",
                    "作用", "确保并打印唯一放图目录，列出当前可用图片名（最多显示 15 个）",
                    "目录", "<gameDir>/config/slideprojector/images/；版本隔离时为 versions/<版本名>/config/slideprojector/images/",
                    "格式", "PNG / JPG / JPEG",
                    "影响", "只读；不构建、不改配置");
            case "image" -> detail(source, "image <名字>",
                    "语法", "/projector image <名字>",
                    "用法", "不带参数时等同 /projector images，列出图片目录和清单；带名字时切换图片",
                    "作用", "切换图片：设置配置中的 image，并从磁盘重新读取、解码到内存",
                    "参数", "普通名字不含扩展名时在 images/ 下按 .png/.jpg/.jpeg 查找；也可写完整文件名；含 /、\\ 或 : 时按直接路径读取；不能含空格",
                    "触发", "标记待构建；autobuild on 时自动开始构建，否则用 /projector build",
                    "注意", "读取失败会报错且不替换上一份已显示结果；没有 reload 命令，改图片文件后再次执行 /projector image <当前名字> 重载");
            case "probe" -> detail(source, "probe",
                    "语法", "/projector probe",
                    "作用", "用当前机位参数从画面中心及上下左右各偏 0.15 打 5 条射线，报告命中方块、坐标、法线、距机位距离与夹角 cos",
                    "前提", "只能在游戏内使用，需要玩家和世界",
                    "说明", "只读；使用当前配置参数而非已构建结果；可能在尚未 build 时也命中新参数对应的表面");
            case "here" -> detail(source, "here",
                    "语法", "/projector here",
                    "作用", "机位设为玩家当前眼睛位置 (getX, getEyeY, getZ)，朝向设为当前 yaw / pitch；不改变 roll",
                    "触发", "保存并标记待构建；autobuild on 时自动开始构建",
                    "前提", "需要玩家");
            case "goto" -> detail(source, "goto",
                    "语法", "/projector goto",
                    "作用", "向客户端发送 /tp <x> <y> <z>，传送到配置的机位位置",
                    "前提", "游戏内；需要 OP 或开启作弊",
                    "影响", "只发送传送请求；不改配置、不构建");
            case "pos" -> detail(source, "pos",
                    "语法", "/projector pos <x> <y> <z>",
                    "作用", "手动设置机位世界坐标（double，支持小数）",
                    "触发", "保存并标记待构建；autobuild on 时自动开始构建，否则需 /projector build");
            case "rot" -> detail(source, "rot",
                    "语法", "/projector rot <yaw> <pitch> [roll]",
                    "作用", "设置机位朝向；yaw 范围 -360..360，pitch 范围 -90..90，roll 范围 -180..180；省略 roll 时保持当前值",
                    "约定", "yaw 0 朝 +Z、正值向 -X 转；pitch 正值向下；roll 绕视线滚转（正值抬右/逆时针）",
                    "触发", "保存并标记待构建；autobuild on 时自动开始构建");
            case "fov" -> detail(source, "fov",
                    "语法", "/projector fov <度>",
                    "作用", "设置水平视场角（全角），范围 1..179 度（默认 60°）",
                    "触发", "保存并标记待构建；autobuild on 时自动开始构建");
            case "range" -> detail(source, "range",
                    "语法", "/projector range <near> <far>",
                    "作用", "设置投影距离窗口（格），两者范围 0..4096，且 far 必须大于 near（默认 5..50）",
                    "语义", "near 是射线起点前移量，0~near 段的方块完全不检查、不遮挡；far 是最大投射距离",
                    "限制", "只投影玩家周围已加载区块内的表面；范围外不遍历，直接返回空",
                    "触发", "保存并标记待构建；autobuild on 时自动开始构建");
            case "res" -> detail(source, "res",
                    "语法", "/projector res <宽> <高>",
                    "作用", "设置采样网格分辨率，每轴范围 1..4096（默认 256×256）",
                    "说明", "采样按图片归一化矩形做区域平均，与图片像素分辨率无关；命中射线数约等于 宽×高，越大越慢、面片越多",
                    "触发", "保存并标记待构建；autobuild on 时自动开始构建");
            case "budget" -> detail(source, "budget",
                    "语法", "/projector budget <ms>",
                    "作用", "设置每 tick 构建时间预算，范围 0.2..500 ms，默认 100 ms（目标约 10 FPS）",
                    "说明", "越小越稳、构建越慢；每 64 条射线检查一次时间，单条射线很贵时最坏会超出预算一个批次；构建收尾和渲染不计入",
                    "影响", "只保存，不触发构建、不改已有结果");
            case "minpx" -> detail(source, "minpx",
                    "语法", "/projector minpx <px>",
                    "作用", "设置屏幕空间剔除阈值，范围 0..16 像素：估算屏幕宽度小于该值的面片不绘制；0 表示不剔除",
                    "说明", "只影响渲染，不触发构建、不改变已有结果；默认配置 1.2（minQuadPixels）");
            case "edge" -> detail(source, "edge",
                    "语法", "/projector edge <blocks>",
                    "作用", "设置 raw 模式的面片边长上限，范围 0.01..1.0 格（默认 0.5）",
                    "说明", "raw 模式实际边长按命中距离与入射角自适应并受该上限截断，内部最小边长 0.05 格；block 模式固定 1 格面片，不使用此值",
                    "触发", "保存并标记待构建；autobuild on 时自动开始构建");
            case "cap" -> detail(source, "cap",
                    "语法", "/projector cap <n>",
                    "作用", "设置 raw 模式面片数硬上限，范围 1000..5000000（默认 3000000）；超过上限的命中不再生成面片",
                    "说明", "block 模式不使用该上限",
                    "触发", "保存并标记待构建；autobuild on 时自动开始构建");
            case "offset" -> detail(source, "offset",
                    "语法", "/projector offset <blocks>",
                    "作用", "设置面片沿命中面法线的外偏移，范围 0.001..0.5 格（默认配置 0.01），用于缓解与方块表面共面的闪烁（z-fighting）",
                    "说明", "对 raw 和 block 两种结果都生效",
                    "触发", "保存并标记待构建；autobuild on 时自动开始构建");
            case "gizmo" -> detail(source, "gizmo",
                    "语法", "/projector gizmo on|off",
                    "作用", "开关机位指示器（青色方块与光柱）；只有玩家距机位在 gizmoShowRange（默认 32 格）内时才显示",
                    "说明", "只改显示设置并写配置，不触发构建；指针长度 = (range 的 near + far) / 2，显示范围由 gizmoShowRange（默认 32 格）控制");
            case "mode" -> detail(source, "mode",
                    "语法", "/projector mode raw|block",
                    "作用", "设置投影模式。raw：每条射线一个面片（亚格精度、尺寸自适应，支持 edge/cap）；block：按方块面合并，一个方块面一个 1×1 面片；默认 raw",
                    "说明", "切换后保存并标记待构建；autobuild on 时自动开始构建；构建完成前画面仍显示上一次的结果，status 会显示实际显示模式");
            default -> {
                source.sendError(Component.literal("未知帮助主题：" + topic));
                source.sendFeedback(Component.literal("可用主题：" + String.join(", ", TOPICS)));
                yield 0;
            }
        };
    }

    private static int overview(FabricClientCommandSource source) {
        send(source,
                "-",
                "感谢您使用幻灯机 (Slide Projector)！",
                "本模组的核心功能即为现实中的幻灯机，将图片的色块投射到世界中的结构上！",
                "您需要：配置图片（已有默认图：test.jpg）→ 配置机位 → 构建投影",
                "",
                "以下是具体命令介绍：",
                "/projector image: 展示图片的存储目录和已有图片",
                "/projector image <name>: 切换到目录中名称为<name>的图片",
                "/projector here: 将投影机位完全对齐到玩家的位置和朝向（不改变滚转角度）",
                "/projector res <w> <h>: 以宽 <w>、高 <h> 的分辨率采样原图中的像素，初次启用的默认配置为256×256",
                "/projector range <near> <far>: 在离机位<near>到<far>格的范围内投影，初次启用的默认配置为5~50",
                "您可以通过一个显示在世界中的小指针来直观查看投影方向和大致范围。",
                "/projector build: 构建本次投影",
                "/projector (on或off): 显示或者暂时隐藏投影",
                "",
                "注意！如果您的采样分辨率非常高，或者投影范围非常大，在构建时会暂时严重卡顿！构建完成后恢复正常。",
                "如果您的设备性能较弱，请适当降低采样分辨率和投影范围（投影范围大小以<far>和<near>的差值衡量，例如 range 1000 1050 依然对设备较为友好）。",
                "高分辨率的投影构建后会增加渲染的压力，建议仅在需要精确投影图时采用高分辨率采样。",
                "构建的区域范围依赖于渲染距离！投影生成的范围取决于渲染范围和range范围的交集，如果您想获得很大空间范围的投影，请调大渲染距离；如果您想仅在局部范围投影并减小渲染压力，请使用较小的渲染距离。",
                "",
                "本模组的构建时帧率目标下限为10（软预算），建议在构建时不要移动，聊天框内会显示构建进度！",
                "",
                "以上即为基础命令！以下为进阶功能：",
                "/projector status: 展示当前的配置和性能数据",
                "/projector fov <deg>: 手动设置水平视场角（默认 60°）",
                "/projector pos <x> <y> <z>: 手动设置机位坐标",
                "/projector rot <yaw> <pitch> [roll]: 手动设置偏航角、俯仰角、滚转角",
                "/projector autobuild (on或off): 决定参数更新时是否自动重新构建（默认值为 off）",
                "/projector mode (raw或block): 切换投影模式（默认值为raw）",
                "  raw表示按照设定采样精度逐射线投影（每条射线一个面片，亚格精度）",
                "  block表示将落在同一方块面上的多个色块合并为一个，并将大小调整为刚好一格",
                "/projector gizmo (on或off): 开关指针",
                "/projector goto: 将玩家自己传送至机位处",
                "",
                "以下为调试类命令：",
                "/projector budget <ms>: 每tick构建时间预算；0.2–500ms，默认100ms（≈10FPS目标）；软预算；每64条射线检查一次；只保存，不触发构建",
                "/projector minpx <px>: 屏幕像素剔除阈值；0–16px，默认1.2；面片估算屏幕宽度小于该值不绘制；只影响渲染，不构建",
                "/projector edge <blocks>: raw模式面片边长上限；0.01–1.0格，默认0.5；实际边长按距离/入射角自适应，内部最小0.05格；block 模式不用",
                "/projector cap <n>: raw模式面片数硬上限；1000–5000000，默认3000000；超过上限的命中不生成面片；block模式不用",
                "/projector offset <blocks>: 面片沿法线外偏移；0.001–0.5格，默认0.01；缓解z-fighting；raw和block都生效",
                "/projector probe: 用当前机位参数打5条射线（中心及上下左右各偏0.15），报告命中方块、坐标、法线、距离和夹角cos；只读，不构建",
                "",
                "如果您需要获得某个命令的完整字段说明：/projector help <命令名>（Tab可补全）",
                "-");
        return 1;
    }

    private static int detail(FabricClientCommandSource source, String title, String... labelAndValue) {
        send(source, "命令: " + title);
        for (int i = 0; i + 1 < labelAndValue.length; i += 2) {
            send(source, String.format(Locale.ROOT, "%-4s | %s", labelAndValue[i], labelAndValue[i + 1]));
        }
        return 1;
    }

    private static int send(FabricClientCommandSource source, String... lines) {
        for (String line : lines) {
            source.sendFeedback(Component.literal(line));
        }
        return 1;
    }
}
