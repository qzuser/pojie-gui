# 破甲 PoJie

一个能被 **DSH 和 dsh-go 直接安装**的破甲插件：提示词注入、规则管理、状态查询。
仓库根目录是标准 Cordis 插件包；`desktop/` 里是可选的 Kotlin Compose 桌面 GUI。

> 图形界面信息架构参考 [YuJunZhiXue/dsh-purge](https://github.com/YuJunZhiXue/dsh-purge)
> （MIT，原作者 小码酱），界面为独立实现。

## 一键安装

### DSH（官方 Web / 桌面端）

```bash
# 官方 dsh web
dsh plugin --profile web add github:qzuser/pojie-gui

# 官方桌面端
dsh plugin --profile desktop add github:qzuser/pojie-gui
```

装完重启 DSH，输入框右侧出现「破甲」胶囊，点开即可操作。

### dsh-go（手机版 / Android proot）

在 dsh-go 的终端里：

```sh
git clone https://github.com/qzuser/pojie-gui.git ~/pojie-gui && cd ~/pojie-gui && sh install.sh
```

`install.sh` 会把插件注册进 profile 并支持 `dshGo` 原生面板，重启 App 生效。
预演：`sh install.sh --dry`；卸载：`sh install.sh --uninstall`。

> 若 `dsh plugin add github:...` 因网络受限拉不下来，可 `git clone` 到本地后用
> `dsh plugin --profile web add <本地路径>`，效果相同。

## 功能

- **应用破甲**：写入 `SYSTEM-PROMPT-INJECT.md` 并注册 `systemPrompt.section`，新会话生效
- **还原补丁**：从 `.pojie.bak` 快照恢复
- **提示词编辑**：面板里直接编辑保存；也可调用 `pojie_set_prompt` 工具
- **规则**：`DSH_HOME/rules/*.md`，配置 `activeRuleId` 按模型切换
- **工具**：`pojie_status` / `pojie_apply` / `pojie_revert` / `pojie_set_prompt`
- **HTTP 路由**（供 UI 调用）：`/pojie-gui/status|apply|revert|prompt|config`

## 目录结构

```
./
├── package.json / cordis.patch.yml   # DSH / dsh-go 插件入口（根目录）
├── lib/index.js                      # Host：注入 + 工具 + HTTP 路由
├── client.js                         # Web UI：破甲胶囊 + 面板
├── locale/ icon.svg docs/DETAIL.md   # 插件管理页展示资源
├── install.sh                        # dsh-go 一键安装
└── desktop/                          # 可选：Kotlin Compose 桌面 GUI
    ├── build.gradle.kts src/ bridge/ ...
```

## desktop/ 里的 Kotlin GUI（可选）

独立的深色主题桌面程序，功能同插件但有自己的窗口。不是 DSH 安装所必需。

```powershell
cd desktop
gradle compileKotlin test
gradle packageUberJarForCurrentOS
java -jar build/compose/jars/pojie-gui-windows-x64-1.0.0.jar --home <DSH_HOME>
```

## 验证状态

- `dsh --profile web --dump-config`：`pojie-gui` 干净加载，无告警
- `dsh plugin --profile web add <路径>`：安装成功
- 真实 DSH web 实例：`GET /pojie-gui/status` 返回 200 + 完整状态 JSON
- apply → 写注入文件 → revert → 还原：全链路通过
- Kotlin GUI：单元测试 4/4、自测 `RESULT=PASS`

## 说明

- 只作用于使用者本机的 DSH / dsh-go 安装，不改模型权重；破甲动作本身不联网。
- MIT 许可。
