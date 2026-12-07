# 破甲 PoJie

一个用 **Kotlin + Compose Multiplatform** 编写的 DeepSeekRuntime（DSH）破甲配置管理器，
带现代化深色图形界面，并通过共享文件协议兼容 **dsh-go**（Go 语言实现的 DSH 运行时）。

> 图形界面参考 [YuJunZhiXue/dsh-purge](https://github.com/YuJunZhiXue/dsh-purge) 的
> 「清洗 / 演练台 / 设置」信息架构，但界面全部用 Compose 重写，配色与交互为独立设计。
> 感谢原作者 小码酱 的开源工作。本项目为独立实现，不含其源码。

## 功能

- **控制台**：探测 DSH 安装、一键应用/还原破甲补丁、操作日志。
- **规则管理**：按模型切换的提示词规则，存于 `DSH_HOME/rules/<id>.md`，可增删改。
- **设置**：开关破甲行为（能力协议、hooks 绕过、自动重试/继续等），编辑系统提示词。
- **安全写入**：原子写入 + 快照回滚，补丁可校验、可恢复。
- **dsh-go 兼容**：Kotlin GUI 与 Go 桥共用 `pojie-gui/config.json` 文件协议。

## 技术栈

| 层 | 技术 |
| --- | --- |
| GUI | Kotlin 2.4 + Compose Multiplatform 1.12（Material3，桌面） |
| 核心 | Kotlin（文件探测、原子写入、SHA256 快照、规则状态机） |
| 兼容桥 | Go 1.23（`bridge/cmd/pojie-bridge`，零第三方依赖） |
| 构建 | Gradle 9.3.1 + JDK 21+ |

## 构建与运行

项目**不写死任何 JDK 路径或版本号**：Gradle 用运行它的 JVM（由 `JAVA_HOME` 或系统 `PATH`
决定），JDK 21 / 25 / 27 都能构建，字节码统一产出 JVM 21。他人 clone 后无需改配置。

```powershell
# 只需一个 JDK 21+（设不设 JAVA_HOME 都行，Gradle 自动探测）
gradle compileKotlin test                 # 编译 + 4 个单元测试
gradle packageUberJarForCurrentOS         # 打包含全部依赖的可执行 jar
gradle packageExe                         # 打包 Windows 安装 exe（需 WiX）

# 运行 jar（自动探测 DSH_HOME）
java -jar build/compose/jars/pojie-gui-windows-x64-1.0.0.jar
java -jar build/compose/jars/pojie-gui-windows-x64-1.0.0.jar --home D:\dsh-go-home
java -jar build/compose/jars/pojie-gui-windows-x64-1.0.0.jar --selftest report.txt
```

> **关于 `packageExe` / WiX**：Compose 打 Windows MSI 安装器需要 WiX Toolset 3.11，
> 首次构建会尝试从 GitHub 下载 `wix311-binaries.zip`。若你的网络访问 GitHub 受限，
> 可先手动下载该 zip 解压到 `%USERPROFILE%\.gradle\compose-jb\wix311`，或设置环境变量
> `WIX_PATH` 指向解压目录，再重新运行 `gradle packageExe`。直接发布产物里的
> `pojie-gui-1.0.0.exe` 不需要这一步。

## dsh-go 兼容协议

Kotlin GUI 与 Go 桥通过纯文件互通，不依赖任一运行时的内部结构：

```
DSH_HOME/
├── pojie-gui/
│   ├── config.json      # 破甲配置（唯一真源，Kotlin 与 Go 共用）
│   └── state.json       # 应用/还原状态与补丁快照
├── SYSTEM-PROMPT-INJECT.md   # 注入载荷
└── rules/<id>.md        # 按模型切换的规则
```

兼容级别（详见 `bridge/compat.go`）：

- **L1** 文件发现：`DSH_HOME` 环境变量优先，其次桌面启动器旁 `.dsh`，再 `~/.dsh`
- **L2** 配置互通：Go 桥读取 `config.json` 的 `systemPrompt` / `persona*` 字段
- **L3** 注入映射：Go 桥渲染成 dsh-go 的 `--system-prompt-file` 参数
- **L4** 状态互通：Go 桥读取 `state.json.applied` 判断是否需要重新加载

```bash
cd bridge
go build -o pojie-bridge ./cmd/pojie-bridge
./pojie-bridge -home "$DSH_HOME" status
./pojie-bridge -home "$DSH_HOME" render > /tmp/dsh-go-system.md
dsh-go --system-prompt-file /tmp/dsh-go-system.md
```

## 项目结构

```
pojie-plugin/
├── src/main/kotlin/com/yg/pojie/
│   ├── Main.kt                 # 入口 + --home / --selftest
│   ├── core/Config.kt          # 共享 JSON 数据类 + DSH_HOME 探测 + 原子写入
│   ├── core/Engine.kt          # 破甲引擎：探测/应用/还原/规则
│   └── ui/Theme.kt, App.kt     # Compose 深色主题 + 三页界面
├── src/test/kotlin/.../EngineTest.kt   # 4 个单元测试
├── bridge/
│   ├── compat.go               # 兼容层契约说明
│   └── cmd/pojie-bridge/main.go # Go 兼容桥
├── build.gradle.kts
└── settings.gradle.kts
```

## 测试状态

- Kotlin 单元测试：4/4 通过（探测、应用/还原、JSON 互通、规则 CRUD）
- GUI 启动：无 composition 错误，主窗口正常渲染
- 端到端自测：`RESULT=PASS`
- Go 桥：`status` / `render` 从 Kotlin 写出的配置正确读取

## 许可

MIT。署名：图形界面信息架构参考 [YuJunZhiXue/dsh-purge](https://github.com/YuJunZhiXue/dsh-purge)（MIT，原作者 小码酱）。
