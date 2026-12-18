# Release / 发布流程

## 中文

- 活跃分支：`main`，包含全部 Minecraft 版本的源码。
- 旧分支 `mc26.2`、`mc26.3`、`mc1.21.1` 只保留历史，不再用于新版本发布。
- 发版前，把 `versions/mc26.2/gradle.properties`、`versions/mc26.3/gradle.properties`、`versions/mc1.21.1/gradle.properties` 中的 `mod_version` 改成同一个版本号。
- 从仓库根目录分别构建三个版本。
- 提交到 `main` 后，在 `main` 上创建 tag：`v<版本号>`。一个 tag 覆盖三个 Minecraft 版本。
- 不再使用 `mc26.2-v*`、`mc26.3-v*`、`mc1.21.1-v*` 这种分支级发布 tag。
- 每个模组版本只创建一个 GitHub Release，上传三个 jar；不要再为每个 Minecraft 版本分别创建 Release。
- 旧的 tag 和 Release 不要移动、改名或删除。

## English

- The active branch is `main`; it contains the sources for every Minecraft version.
- The old `mc26.2`, `mc26.3`, and `mc1.21.1` branches are kept for history only and are no longer used for new releases.
- Before releasing, set `mod_version` in all three `versions/mc*/gradle.properties` files to the same version.
- Build all three versions from the repository root.
- After committing to `main`, create a tag on `main`: `v<version>`. One tag covers all three Minecraft versions.
- Do not use branch-level release tags such as `mc26.2-v*`, `mc26.3-v*`, or `mc1.21.1-v*` anymore.
- Create exactly one GitHub Release per mod version and upload all three jars. Do not create a separate Release for each Minecraft version.
- Never move, rename, or delete existing tags and Releases.
