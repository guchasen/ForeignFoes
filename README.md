# Foreign Foes

Minecraft 1.20.1 Forge 模组，模组 ID 为 `foreignfoes`。

## 开发

使用 JDK 17。用 IDE 导入此目录为 Gradle 工程，并将 Gradle JVM 设为 JDK 17。在 Windows PowerShell 中可以运行以下命令。

| 操作 | 命令 |
| --- | --- |
| 构建模组 | `.\gradlew.bat build` |
| 启动开发客户端 | `.\gradlew.bat runClient` |
| 启动开发服务端 | `.\gradlew.bat runServer` |
| 运行数据生成 | `.\gradlew.bat runData` |

模组入口位于 `src/main/java/foreignfoes/ForeignFoes.java`。构建产物位于 `build/libs/`，可放入 Minecraft 1.20.1 Forge 实例的 `mods` 目录。

在游戏实例中安装 Foreign Foes 时，客户端和服务端的 `mods` 目录都需要放入 [GeckoLib 4.8.6（Minecraft 1.20.1 Forge）](https://www.curseforge.com/minecraft/mc-mods/geckolib/files/9842853)。开发环境由 Gradle 自动下载依赖。

## 许可证

本项目采用 [MIT 许可证](LICENSE)。
