# 往期源码

这些是历史版本，功能与当前版本一致，仅用于维护旧整合包或对照实现。当前主力版本在上一级目录（`enderlink-26.1.2-forge/`、`enderlink-26.1-fabric/`）。

挑目录看名字就够了：`enderlink-<Minecraft 版本>-<加载器>`。下表是每个目录的确切配置。

| 目录 | Minecraft | 加载器 | Fabric API | Java | 构建 |
| --- | --- | --- | --- | --- | --- |
| `enderlink-1.12.2-forge` | 1.12.2 | Forge 14.23.5.2859 | — | 8 | gradlew |
| `enderlink-1.16.5-forge` | 1.16.5 | Forge 36.2.34 | — | 8 | gradlew |
| `enderlink-1.16.5-fabric` | 1.16.5 | Fabric 0.15.11 | 0.42.0+1.16 | 8 | gradlew |
| `enderlink-1.18.2-forge` | 1.18.2 | Forge 40.3.0 | — | 17 | gradlew |
| `enderlink-1.18.2-fabric` | 1.18.2 | Fabric 0.15.11 | 0.77.0+1.18.2 | 17 | gradlew |
| `enderlink-1.20.1-forge` | 1.20.1 | Forge 47.4.0 | — | 17 | gradlew |
| `enderlink-1.20.1-fabric` | 1.20.1 | Fabric 0.16.14 | 0.92.6+1.20.1 | 17 | gradlew |
| `enderlink-1.21.1-forge` | 1.21.1 | Forge 52.1.14 | — | 21 | gradlew |
| `enderlink-1.21.1-fabric` | 1.21.1 | Fabric 0.16.14 | 0.115.6+1.21.1 | 21 | gradlew |
| `enderlink-1.21.11-fabric` | 1.21.11 | Fabric 0.20.1 | 0.141.7+1.21.11 | 21 | gradlew |
| `enderlink-1.21.11-fabric-legacy` | 1.21.11 | Fabric 0.20.1 | 0.141.7+1.21.11 | 21 | gradlew |
| `enderlink-26.1-forge` | 26.1 | Forge 62.0.9 | — | 25 | javac |

Fabric 工程一律需要 Fabric API，上表列出的是构建时使用的版本，实际安装用同版本或更高即可。
1.12.2 的语言文件是 `.lang` 格式，其余版本是 `.json`。

`enderlink-1.21.11-fabric-legacy` 是 1.21.11 的首版实现，`enderlink-1.21.11-fabric` 是后来重写的版本，两者行为一致，前者保留仅作对照，新代码不要往 legacy 里加。

## 构建

标 `gradlew` 的目录：`./gradlew build`，产物在 `build/libs/`。
标 `javac` 的目录（26.1 Forge）：目录里只有源码、`cp.template.txt` 和 `gen_cp.ps1`。先生成本机 classpath，再编译：

```powershell
.\gen_cp.ps1 -McRoot "D:\你的\.minecraft"
$cp = (Get-Content .\cp.txt -Raw).Trim()
$files = Get-ChildItem -Recurse .\src\main\java -Filter *.java | ForEach-Object { $_.FullName }
& "C:\path\to\jdk-25\bin\javac.exe" -d out -encoding UTF-8 --release 25 -cp $cp $files
```
