# 破甲 PoJie

让 DSH 与 dsh-go 都能直接安装的破甲插件：提示词注入、规则管理、状态查询。

## 安装

### DSH（官方 Web / 桌面端）

```bash
dsh plugin --profile web add github:qzuser/pojie-gui
# 桌面端：
dsh plugin --profile desktop add github:qzuser/pojie-gui
```

装完重启 DSH，在输入框右侧出现「破甲」胶囊，点开即可操作。

### dsh-go（手机版 / Android proot）

在 dsh-go 的终端里：

```sh
git clone https://github.com/qzuser/pojie-gui.git ~/pojie-gui && cd ~/pojie-gui && sh install.sh
```

`install.sh` 会把插件注册进 profile 并启用 `dshGo` 原生面板，重启 App 生效。

## 功能

- **应用破甲**：写入 `SYSTEM-PROMPT-INJECT.md` 并注册 `systemPrompt.section`，新会话生效
- **还原补丁**：从 `.pojie.bak` 快照恢复
- **提示词编辑**：面板里直接编辑并保存
- **规则**：`DSH_HOME/rules/*.md`，设置 `activeRuleId` 即可按模型切换
- **工具**：`pojie_status` / `pojie_apply` / `pojie_revert` / `pojie_set_prompt`

## 说明

- 只作用于使用者本机的 DSH / dsh-go 安装，不改模型权重，不联网。
- 图形界面信息架构参考 [YuJunZhiXue/dsh-purge](https://github.com/YuJunZhiXue/dsh-purge)（MIT，原作者 小码酱），界面为独立实现。
