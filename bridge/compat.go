// PoJie GUI ↔ dsh-go 兼容桥契约说明（中文）
//
// 背景：官方 DeepSeekRuntime 是 Node.js/Cordis 实现，社区另存在 Go 语言实现
// （下称 dsh-go）。为了让同一个"破甲"配置在两种运行时之间互通，本项目不直接
// 依赖任一语言的内部结构，而是约定一份纯文件协议。Kotlin GUI 写这份协议，
// Go 兼容桥（cmd/pojie-bridge）读这份协议并映射为 dsh-go 可消费的注入文件。
//
// ── 目录布局（相对 DSH_HOME）────────────────────────────────────────────
//   pojie-gui/config.json   Kotlin 与 Go 共用的破甲配置（唯一真源）
//   pojie-gui/state.json    应用/还原状态与补丁快照
//   SYSTEM-PROMPT-INJECT.md 注入载荷（Node 与 Go 运行时都读它）
//   rules/<id>.md           按模型切换的规则文件
//
// ── 兼容级别 ──────────────────────────────────────────────────────────────
//   L1  文件发现：DSH_HOME 环境变量优先，其次桌面启动器旁 .dsh，再 ~/.dsh
//   L2  配置互通：Go 桥读取 config.json 的 systemPrompt / persona* 字段
//   L3  注入映射：Go 桥把配置渲染成 dsh-go 的 --system-prompt-file 参数
//   L4  状态互通：Go 桥读取 state.json.applied 判断是否需要重新加载
//
// ── 使用（dsh-go 侧）───────────────────────────────────────────────────────
//   go build -o pojie-bridge ./cmd/pojie-bridge
//   ./pojie-bridge -home "$DSH_HOME" status
//   ./pojie-bridge -home "$DSH_HOME" render > /tmp/dsh-go-system.md
//   dsh-go --system-prompt-file /tmp/dsh-go-system.md
//
// 这条链路与 Kotlin GUI 完全解耦：GUI 负责好看和易用，Go 桥负责在 dsh-go
// 运行时里落地同一份配置。两者对 config.json 的字段解释必须一致，改动时
// 请同步更新 src/main/kotlin/com/yg/pojie/core/Config.kt。
package main
