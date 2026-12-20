# EnderLink — 共享末影箱

把末影箱变成一个 27 格的共享仓库：频道内所有人看到的是同一批东西，加人靠邀请，对方在聊天栏点一下「接受」即可；对谁不放心就逐格禁取——红框标着，看得见、拿不走，其他人的权限不受影响；成员、权限、备份都收进总控制台，原版末影箱里的存货能一键搬进来，每次改动都留快照，误删可整体回滚，还原另有防刷校验，堵住靠反复回滚复制物品的路子。

一个模组，一个仓库。`源码/` 外层放当前主力版本，往期版本收在 `往期源码/` 里；每个目录对应一个「Minecraft 版本 + 加载器」组合，功能完全一致，代码同源。

```
源码/
  enderlink-26.1.2-forge/   当前版本（Forge 线）
  enderlink-26.1-fabric/    当前版本（Fabric 线）
  enderlink-26.3-fabric/    当前版本（Fabric 线，26.3）
  往期源码/                  其余 12 个版本，按 MC 版本从旧到新排列
  语言工具/                  10 种语言的母本与分发脚本
MOD/                        15 个已构建的 jar
```

## 快速定位

- **只想装来玩**：不必克隆。取 `MOD/` 里对应版本的 jar 丢进 `mods/`，Fabric 版本还要装 Fabric API
- **想改代码**：从 `源码/enderlink-26.1.2-forge/`（Forge）或 `源码/enderlink-26.1-fabric/`（Fabric）入手，这两个是当前维护版本；26.3 的 Fabric 版在 `源码/enderlink-26.3-fabric/`，与 26.1 同源，只换了新版的几处入口 API
- **要某个旧版本**：进 `源码/往期源码/`，目录名就是「MC 版本 + 加载器」，该目录的 README 列了每个工程的确切配置

## 版本矩阵

| Minecraft | Forge | Fabric | Fabric API | Java | 构建 |
| --- | --- | --- | --- | --- | --- |
| 1.12.2 | 14.23.5.2859 | — | — | 8 | gradlew |
| 1.16.5 | 36.2.34 | Loader 0.15.11 | 0.42.0+1.16 | 8 | gradlew |
| 1.18.2 | 40.3.0 | Loader 0.15.11 | 0.77.0+1.18.2 | 17 | gradlew |
| 1.20.1 | 47.4.0 | Loader 0.16.14 | 0.92.6+1.20.1 | 17 | gradlew |
| 1.21.1 | 52.1.14 | Loader 0.16.14 | 0.115.6+1.21.1 | 21 | gradlew |
| 1.21.11 | — | Loader 0.20.1 | 0.141.7+1.21.11 | 21 | gradlew |
| 26.1 | 62.0.9 | Loader 0.20.1 | 0.155.5+26.1.2 | 25 | javac |
| 26.1.2 | 64.0.8 | — | — | 25 | javac |
| 26.3 | — | Loader 0.20.1 | 0.165.2+26.3 | 25 | javac |

Fabric 版本一律需要 Fabric API。1.12.2 的语言文件是 `.lang`，其余版本是 `.json`。
`往期源码/enderlink-1.21.11-fabric-legacy/` 是 1.21.11 的首版实现，行为与 `往期源码/enderlink-1.21.11-fabric/` 一致，保留仅作对照，新代码不要往 legacy 里加。

## 功能

- **27 格全共享**：频道内所有人共用一个箱子，放进去立刻对其他人可见
- **邀请制加入**：发起邀请后，对方在聊天栏点「接受」即可加入，也可用指令接受/拒绝
- **逐人逐格禁取**：对某个成员锁定某一格，他看得到但拿不走（界面红框提示），不影响其他人
- **总控制台**：成员、权限、备份集中在一个界面管理，不必记指令
- **一键导入原版末影箱**：原版箱里的存货整体搬进来
- **备份与还原**：改动前后留快照，误操作可整体回滚；还原带防刷校验
- **身份校验**：名字与 UUID 双识别，改名不会认错人
- **自绘界面**：格位、数量角标、禁取状态一眼看清

## 构建

带 `build.gradle` 的工程（12 个）：

```bash
./gradlew build
```

编译出的 jar 在 `build/libs/`。首次构建要下载映射与依赖，网络受限时可走 BMCLAPI 镜像。

26.1 / 26.1.2 的 Forge 工程和 26.3 的 Fabric 工程没有走 Gradle，只有源码加一份 classpath 模板 `cp.template.txt`（Forge 117 条；26.3 Fabric 129 条，其中 45 条是 `libs/` 下的 Fabric API 模块）。`cp.txt` 是按机器生成的，不进仓库，先跑脚本生成：

```powershell
.\gen_cp.ps1 -McRoot "D:\你的\.minecraft"
```

`-McRoot` 指向本机 Minecraft 目录（默认取 `%APPDATA%\.minecraft`）。脚本把模板里的占位符换成实际路径，并检查这 117 条是否都存在。然后用 JDK 25 编译：

```powershell
$cp = (Get-Content .\cp.txt -Raw).Trim()
$files = Get-ChildItem -Recurse .\src\main\java -Filter *.java | ForEach-Object { $_.FullName }
& "C:\path\to\jdk-25\bin\javac.exe" -d out -encoding UTF-8 --release 25 -cp $cp $files
```

参数直接传给 `javac`，别写成 `@args.txt` 再引用：工程路径含中文时，参数文件按 ASCII 写出会把路径变成 `??`，javac 会报无效路径。

再把 `out\` 与 `src\main\resources\` 合并成 jar。

## 语言

简体中文、繁體中文、English、Deutsch、Español、Français、日本語、한국어、Português、Русский。

母本在 `源码/语言工具/`：改完 `lang_dispatch.py` 分发到各工程，`lang_repack.py` 写回 jar。

## 许可

MIT License，作者 AL。「Minecraft」是 Mojang Studios 的商标，本项目与其无隶属关系。
