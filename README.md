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

## 暮钟祭主

在创造模式的「Foreign Foes」物品栏中找到「暮钟祭主刷怪蛋」，对开阔平地使用即可召唤。也可以执行 `/summon foreignfoes:duskbell ~ ~ ~8`。暮钟祭主有 500 点生命和 10 点护甲，暂未配置自然生成和专属掉落。

| 起手动作 | 应对方式 |
| --- | --- |
| 单臂横扫 | 躲到侧后方，或退出正面 4.5 格、120° 的扇形区域。 |
| 双钟高举 | 第一声震击命中 3 至 8 格的圆环。贴近避开，或退到 8 格外。 |
| 双钟前推 | 脚下出现半径 2.25 格的标记后，离开圆圈。 |

半血后，青色钟火转为橙色。双钟震击会在 0.8 秒后补击内圈，远程标记也会重新锁定一次。最后一声震击结束后，胸前出现白色星光，此时祭主受到的伤害提高 50%。

## 熔脊帝蝎

在创造模式的「Foreign Foes」物品栏中使用「熔脊帝蝎刷怪蛋」，或执行 `/summon foreignfoes:cinderspine ~ ~ ~10`。帝蝎有 600 点生命和 12 点护甲，八足展开后约 9 格宽，尾刺高约 6 格，适合在开阔地战斗。

直接命中巨钳或尾刺时，实际扣除的生命值也会从该部位的耐久中扣除。快捷栏上方会显示剩余耐久。破坏任一部位会打断当前招式，帝蝎倒地 1.7 秒，期间受到的伤害提高 50%。破坏和未打完的耐久都会随实体保存。

| 部位 | 耐久 | 破坏效果 |
| --- | --- | --- |
| 左钳、右钳 | 各 70 | 对应侧无法再抬钳重砸。两钳都被破坏后，近身时仍会撕咬。 |
| 尾刺 | 55 | 无法再向目标脚下喷毒。拉开距离时仍要侧移躲避冲撞。 |

## 许可证

本项目采用 [MIT 许可证](LICENSE)。
