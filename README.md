# Slide Projector / 幻灯机

[中文](#中文) · [English](#english)

## 下载 / Download

前往 [GitHub Releases](https://github.com/genie-timer/slideprojector/releases) 下载对应 Minecraft 版本的 jar。

Go to [GitHub Releases](https://github.com/genie-timer/slideprojector/releases) and download the jar for your Minecraft version.

## 仓库结构 / Repository Layout

- `main` — 当前活跃分支，包含所有版本的源码；新版本从这里打 tag 并发布。
- `versions/mc26.2/` — Minecraft 26.2
- `versions/mc26.3/` — Minecraft 26.3
- `versions/mc1.21.1/` — Minecraft 1.21.1
- 旧分支 `mc26.2`、`mc26.3`、`mc1.21.1` 仅保留迁移前的历史，不再更新。

发布约定：每个模组版本一个 GitHub Release，tag 为 `v<版本号>`，同一个 Release 附带上面三个 Minecraft 版本的 jar。

`main` is the active branch and contains the sources for all Minecraft versions. Releases are tagged here as `v<version>`, with one GitHub Release containing the jars for all three Minecraft versions. The old `mc26.2`, `mc26.3`, and `mc1.21.1` branches are kept only as pre-migration history and are no longer updated.

发布流程见 [RELEASING.md](RELEASING.md)。See [RELEASING.md](RELEASING.md) for the release workflow.

## 中文

本模组把图片按给定的机位投射到 Minecraft 世界的方块表面上。可以用它辅助建筑、校准透视关系，以及挑选或核对颜色。

客户端 Fabric 模组，服务器不需要安装。

### 环境

- Minecraft **26.2**（`versions/mc26.2`）、**26.3**（`versions/mc26.3`）、**1.21.1**（`versions/mc1.21.1`）
- Fabric Loader **0.19.5 或更高**（26.x）、**0.16.10 或更高**（1.21.1）
- Java **25**（26.x）、**21**（1.21.1）
- Fabric API：26.2 用 `0.161.2+26.2`，26.3 用 `0.169.4+26.3`，1.21.1 用 `0.116.19+1.21.1`

### 安装

1. 安装 Fabric Loader，并创建对应 Minecraft 版本的 Fabric 游戏配置；
2. 把 Fabric API 和本模组的 jar 放进 `.minecraft/mods/`；
3. 启动游戏；
4. 进入世界后执行 `/projector help` 或 `/projector` 查看帮助。

`test.jpg` 是模组内置的默认图片，不需要另外下载。

### 首次进入存档

进入一个还没有投影配置的单人存档时，模组会创建该存档的配置，并在聊天栏提示：

```text
输入/projector help以获取帮助
```

### 配置与图片

- 单人存档配置：`<世界存档目录>/slideprojector/config.json`
- 多人服务器配置：`<游戏目录>/config/slideprojector.json`
- 图片目录：`<游戏目录>/config/slideprojector/images/`

单人存档首次进入且没有存档配置时，会把实例配置复制过去作为初始配置。图片库由所有存档共享。

图片支持 PNG / JPG / JPEG。透明像素（alpha < 8）会被跳过，可用来制作镂空投影。`/projector images` 中标注“（内置）”的图片来自模组 jar。文件名一般不带扩展名，例如 `images/test.jpeg` 用 `/projector image test` 选择；也可以填写完整文件名或绝对路径。

### 语言

游戏内命令反馈、错误信息和帮助内容会跟随 Minecraft 的语言设置。

### 快速开始

```text
/projector image test
/projector here
/projector fov 64.65
/projector rot -155.83 -27.66 0.19
/projector range 5 50
/projector res 256 256
/projector build
```

修改参数默认只保存，不自动构建；执行 `/projector build` 才会开始构建。

### 命令

| 命令 | 说明 |
|---|---|
| `status` | 显示配置、构建进度和性能数据 |
| `help [命令名]` | 显示帮助总览或某条命令的详细说明 |
| `on` / `off` | 显示 / 隐藏投影；保留已有结果，不重新构建 |
| `build` | 立即开始一次构建 |
| `autobuild on` / `autobuild off` | 参数更新后是否自动构建一次（默认 off） |
| `images` 或 `image` | 显示图片目录和可用图片 |
| `image <名字>` | 切换图片并重新读取图片文件 |
| `probe` | 从当前机位打 5 条射线，报告命中方块、法线、距离和夹角 |
| `here` | 将机位对齐到玩家当前眼睛位置与朝向（不改变 roll） |
| `goto` | 传送到机位位置（需要 OP 或开启作弊） |
| `pos <x> <y> <z>` | 手动设置机位坐标 |
| `rot <yaw> <pitch> [roll]` | 设置偏航角、俯仰角，可选滚转角 |
| `fov <度>` | 设置水平视场角（1..179，默认 60） |
| `range <near> <far>` | 设置投射距离窗口（0..4096，far 必须大于 near，默认 5..50） |
| `res <宽> <高>` | 设置采样网格分辨率（1..4096，默认 256×256） |
| `budget <ms>` | 每 tick 构建时间预算（0.2..500 ms，默认 100 ms） |
| `minpx <px>` | 屏幕像素剔除阈值（0..16 px，默认 1.2） |
| `edge <格>` | raw 模式面片边长基准上限（0.01..1.0，默认 1.0；有效上限随距离/入射角放宽） |
| `cap <n>` | raw 模式面片数硬上限（1000..5000000，默认 3000000） |
| `offset <格>` | 面片沿法线外偏移（0.001..0.5，默认 0.01） |
| `gizmo on` / `gizmo off` | 开关表示机位和投射方向的指针；指针长度为 `(near + far) / 2` |
| `mode raw` / `mode block` | 切换投影模式 |

### 投影模式

- `raw`：每条射线一个面片，亚格精度，默认模式；
- `block`：每个方块面合并为一个 1×1 面片。

切换模式默认只保存，执行 `/projector build` 后才会应用；开启 `autobuild` 时会在参数改动后自动构建。

### 构建

26.x 版本需要 JDK 25，1.21.1 需要 JDK 21 或更高。在仓库根目录执行，例如：

```bash
./gradlew -p versions/mc26.2 build
```

Windows 上也可以：

```bat
gradlew.bat -p versions\mc26.2 build
```

构建其他版本时把 `mc26.2` 换成 `mc26.3` 或 `mc1.21.1`。产物位于 `versions/<版本>/build/libs/slideprojector-<version>.jar`。

### 许可证

本项目采用 **GNU Lesser General Public License v3.0 only**（LGPL-3.0-only）。完整文本见 [LICENSE](LICENSE)。

### 贡献

欢迎提 issue、报 bug、给建议。

不接受未经事先沟通的代码 PR：本项目可能涉及商业授权，合并外部代码会让版权归属复杂化。如果你有想改的地方，请先开 issue 讨论。

### 致谢

- [Fabric](https://fabricmc.net/)
- Minecraft 是 Mojang Studios 的商标，本项目与 Mojang 无关。

## English

This mod projects an image onto block surfaces in the Minecraft world from a chosen camera position. It can help with building, checking perspective, and picking or verifying colors.

Client-side Fabric mod; the server does not need it.

### Requirements

- Minecraft **26.2** (`versions/mc26.2`), **26.3** (`versions/mc26.3`), or **1.21.1** (`versions/mc1.21.1`)
- Fabric Loader **0.19.5 or higher** (26.x), **0.16.10 or higher** (1.21.1)
- Java **25** (26.x), **21** (1.21.1)
- Fabric API: `0.161.2+26.2` for 26.2, `0.169.4+26.3` for 26.3, `0.116.19+1.21.1` for 1.21.1

### Installation

1. Install Fabric Loader and create a Fabric profile for the matching Minecraft version;
2. Put Fabric API and this mod's jar into `.minecraft/mods/`;
3. Start the game;
4. In a world, run `/projector help` or `/projector` to view the help.

`test.jpg` is the mod's built-in default image and does not need to be downloaded.

### First world entry

When you enter a singleplayer world that has no projector configuration yet, the mod creates a configuration for that save and sends this chat hint:

```text
Type /projector help for help
```

### Configuration and images

- Singleplayer save configuration: `<world save>/slideprojector/config.json`
- Multiplayer server configuration: `<game directory>/config/slideprojector.json`
- Image directory: `<game directory>/config/slideprojector/images/`

When a singleplayer save has no configuration, the instance configuration is copied there as the initial configuration. The image library is shared by all saves.

Images may be PNG / JPG / JPEG. Transparent pixels (alpha < 8) are skipped, which can be used for cutout projections. Images marked “(built-in)” in `/projector images` come from the mod jar. A plain name without an extension is usually used, for example `/projector image test` selects `images/test.jpeg`; a full filename or absolute path is also accepted.

### Language

In-game command feedback, error messages, and help content follow Minecraft's language setting.

### Quick start

```text
/projector image test
/projector here
/projector fov 64.65
/projector rot -155.83 -27.66 0.19
/projector range 5 50
/projector res 256 256
/projector build
```

Parameters are saved without building automatically; run `/projector build` to start a build.

### Commands

| Command | Description |
|---|---|
| `status` | Show configuration, build progress, and performance data |
| `help [command]` | Show the help overview or detailed help for a command |
| `on` / `off` | Show / hide the projection; keeps existing results, does not rebuild |
| `build` | Start a build immediately |
| `autobuild on` / `autobuild off` | Whether to rebuild after parameter changes (default off) |
| `images` or `image` | Show the image directory and available images |
| `image <name>` | Switch images and reload the image file |
| `probe` | Cast 5 rays from the current camera and report hit block, normal, distance, and angle |
| `here` | Align the camera to the player's current eye position and facing (roll unchanged) |
| `goto` | Teleport to the camera position (requires OP or cheats) |
| `pos <x> <y> <z>` | Set the camera position manually |
| `rot <yaw> <pitch> [roll]` | Set yaw, pitch, and optionally roll |
| `fov <degrees>` | Set the horizontal field of view (1..179, default 60) |
| `range <near> <far>` | Set the projection distance window (0..4096, far must exceed near, default 5..50) |
| `res <width> <height>` | Set the sampling grid resolution (1..4096, default 256×256) |
| `budget <ms>` | Build time budget per tick (0.2..500 ms, default 100 ms) |
| `minpx <px>` | Screen pixel culling threshold (0..16 px, default 1.2) |
| `edge <blocks>` | Base raw-mode quad edge limit (0.01..1.0, default 1.0; effective limit relaxes with distance and incidence) |
| `cap <n>` | Raw-mode hard quad count limit (1000..5000000, default 3000000) |
| `offset <blocks>` | Quad offset along the normal (0.001..0.5, default 0.01) |
| `gizmo on` / `gizmo off` | Toggle the camera/direction pointer; pointer length is `(near + far) / 2` |
| `mode raw` / `mode block` | Switch projection mode |

### Projection modes

- `raw`: one quad per ray, sub-block precision, the default mode;
- `block`: merge each block face into one 1×1 quad.

Switching mode is saved without building; it is applied after `/projector build`. With `autobuild` enabled, a build starts after parameter changes.

### Building

The 26.x versions require JDK 25; 1.21.1 requires JDK 21 or higher. From the repository root:

```bash
./gradlew -p versions/mc26.2 build
```

On Windows:

```bat
gradlew.bat -p versions\mc26.2 build
```

For the other versions, replace `mc26.2` with `mc26.3` or `mc1.21.1`. The output is at `versions/<version>/build/libs/slideprojector-<version>.jar`.

### License

This project is licensed under the **GNU Lesser General Public License v3.0 only** (LGPL-3.0-only). See [LICENSE](LICENSE) for the full text.

### Contributing

Issues, bug reports, and suggestions are welcome.

Unrequested code PRs are not accepted: this project may involve commercial licensing, and merging external code complicates copyright ownership. If you want to change something, please open an issue first.

### Credits

- [Fabric](https://fabricmc.net/)
- Minecraft is a trademark of Mojang Studios. This project is not affiliated with Mojang.
