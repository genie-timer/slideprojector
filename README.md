# 幻灯机（Slide Projector）

把一张图片按给定的机位投射到 Minecraft 世界的方块表面上。可以用它辅助建筑、校准透视关系、挑选或核对颜色。

客户端 Fabric 模组，服务器不需要安装。

## 环境

- Minecraft **1.21.1**
- Fabric Loader **0.16.10 或更高**
- Java **21**
- Fabric API（1.21.1 对应版本，必需）

## 安装

1. 安装 Fabric Loader，并创建 Minecraft 1.21.1 的 Fabric 游戏配置；
2. 把 Fabric API 和本模组的 jar 放进 `.minecraft/mods/`；
3. 启动游戏；
4. 进入世界后执行 `/projector help` 或 `/projector` 查看帮助。

`test.jpg` 是模组内置的默认图片，不需要另外下载。

## 首次进入存档

进入一个还没有投影配置的单人存档时，模组会创建该存档的配置，并在聊天栏提示：

```text
输入/projector help以获取帮助 | Type /projector help for help
```

## 配置与图片

- 单人存档配置：`<世界存档目录>/slideprojector/config.json`
- 多人服务器配置：`<游戏目录>/config/slideprojector.json`
- 图片目录：`<游戏目录>/config/slideprojector/images/`

单人存档首次进入且没有存档配置时，会把实例配置复制过去作为初始配置。图片库由所有存档共享。

图片支持 PNG / JPG / JPEG。透明像素（alpha < 8）会被跳过，可用来制作镂空投影。文件名一般不带扩展名，例如 `images/test.jpeg` 用 `/projector image test` 选择；也可以填写完整文件名或绝对路径。

## 快速开始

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

## 命令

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
| `range <near> <far>` | 设置投射距离窗口（0..4096，far 必须大于 near） |
| `res <宽> <高>` | 设置采样网格分辨率（1..4096） |
| `budget <ms>` | 每 tick 构建时间预算（0.2..500 ms，默认 100 ms） |
| `minpx <px>` | 屏幕像素剔除阈值（0..16 px，默认 1.2） |
| `edge <格>` | raw 模式面片边长上限（0.01..1.0，默认 0.5） |
| `cap <n>` | raw 模式面片数硬上限（1000..5000000，默认 3000000） |
| `offset <格>` | 面片沿法线外偏移（0.001..0.5，默认 0.01） |
| `gizmo on` / `gizmo off` | 开关表示机位和投射方向的指针；指针长度为 `(near + far) / 2` |
| `mode raw` / `mode block` | 切换投影模式 |

## 投影模式

- `raw`：每条射线一个面片，亚格精度，默认模式；
- `block`：每个方块面合并为一个 1×1 面片。

切换模式默认只保存，执行 `/projector build` 后才会应用；开启 `autobuild` 时会在参数改动后自动构建。

## 构建

需要 JDK 21。在项目目录执行：

```bash
./gradlew build
```

Windows 上也可以：

```bat
gradlew.bat build
```

产物位于 `build/libs/slideprojector-<version>.jar`。

## 许可证

本项目采用 **GNU Lesser General Public License v3.0 only**（LGPL-3.0-only）。完整文本见 [LICENSE](LICENSE)。

## 贡献

欢迎提 issue、报 bug、给建议。

不接受未经事先沟通的代码 PR：本项目可能涉及商业授权，合并外部代码会让版权归属复杂化。如果你有想改的地方，请先开 issue 讨论。

## 致谢

- [Fabric](https://fabricmc.net/)
- Minecraft 是 Mojang Studios 的商标，本项目与 Mojang 无关。
