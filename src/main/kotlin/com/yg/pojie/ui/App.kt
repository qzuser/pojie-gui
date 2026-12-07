package com.yg.pojie.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yg.pojie.core.*

private enum class Page(val label: String, val icon: ImageVector) {
    Console("控制台", Icons.Default.Dashboard),
    Rules("规则", Icons.Default.Description),
    Settings("设置", Icons.Default.Settings)
}

@Composable
fun App(engine: PoJieEngine) {
    var page by remember { mutableStateOf(Page.Console) }
    var probe by remember { mutableStateOf(engine.probe()) }
    var config by remember { mutableStateOf(engine.loadConfig()) }
    var logs by remember { mutableStateOf(listOf("就绪 · 破甲 GUI 已启动")) }

    fun log(msg: String) { logs = logs + msg }

    fun refresh() {
        probe = engine.probe()
        config = engine.loadConfig()
    }

    PojieTheme.apply {
        Row(Modifier.fillMaxSize().background(PojieTheme.Bg)) {
            // ── 侧边栏 ──
            Column(
                Modifier.width(212.dp).fillMaxHeight()
                    .background(PojieTheme.Surface)
                    .border(1.dp, PojieTheme.Border)
                    .padding(vertical = 24.dp, horizontal = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                            .background(PojieTheme.AccentBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("破", color = Color(0xFF04211C), fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                    Column {
                        Text("破甲 PoJie", color = PojieTheme.Text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("v1.0.0 · dsh-go ready", color = PojieTheme.Muted, fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(32.dp))
                Page.entries.forEach { p ->
                    val selected = page == p
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) PojieTheme.Surface2 else Color.Transparent)
                            .clickable { page = p }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(p.icon, contentDescription = null, tint = if (selected) PojieTheme.Accent else PojieTheme.Muted)
                        Text(p.label, color = if (selected) PojieTheme.Text else PojieTheme.Muted)
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.weight(1f))
                StatusDot(probe.hasPatch, if (probe.hasPatch) "已破甲" else "未应用")
                Text("DSH: ${probe.dshVersion}", color = PojieTheme.Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 14.dp))
            }

            // ── 主内容 ──
            Column(Modifier.fillMaxSize().padding(28.dp)) {
                when (page) {
                    Page.Console -> ConsolePage(engine, probe, config, logs, { refresh() }, { log(it) })
                    Page.Rules -> RulesPage(engine, config, { config = it }, { log(it) })
                    Page.Settings -> SettingsPage(engine, config, { config = it }, { log(it) })
                }
            }
        }
    }
}

@Composable
private fun ConsolePage(
    engine: PoJieEngine, probe: HostProbe, config: PoJieConfig,
    logs: List<String>, refresh: () -> Unit, log: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("控制台", color = PojieTheme.Text, style = MaterialTheme.typography.titleLarge)
        Text("查看宿主状态、应用或还原破甲补丁", color = PojieTheme.Muted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassCard(Modifier.weight(1f)) {
                Text("宿主环境", color = PojieTheme.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(12.dp))
                probe.details.forEach { Text(it, color = PojieTheme.Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 3.dp)) }
            }
            GlassCard(Modifier.weight(1f)) {
                Text("破甲状态", color = PojieTheme.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(12.dp))
                StatusDot(probe.hasPatch, if (probe.hasPatch) "补丁已就位" else "尚未应用")
                Spacer(Modifier.height(8.dp))
                Text("配置启用: ${config.enabled}", color = PojieTheme.Muted, fontSize = 12.sp)
                Text("当前配置: ${config.profile}", color = PojieTheme.Muted, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GradientButton("应用破甲", onClick = {
                val r = engine.apply(config)
                log(r.message); refresh()
            })
            GradientButton("还原补丁", onClick = {
                val r = engine.revert()
                log(r.message); refresh()
            }, danger = true)
            GradientButton("刷新状态", onClick = { refresh(); log("状态已刷新") })
        }

        Spacer(Modifier.height(24.dp))
        Text("操作日志", color = PojieTheme.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(10.dp))
        GlassCard(Modifier.fillMaxWidth().heightIn(min = 160.dp)) {
            logs.takeLast(20).reversed().forEach {
                Text("› $it", color = PojieTheme.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}

@Composable
private fun RulesPage(engine: PoJieEngine, config: PoJieConfig, onConfig: (PoJieConfig) -> Unit, log: (String) -> Unit) {
    var rules by remember { mutableStateOf(engine.listRules()) }
    var editing by remember { mutableStateOf<RuleMeta?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("规则", color = PojieTheme.Text, style = MaterialTheme.typography.titleLarge)
        Text("按模型切换的破甲提示词，存于 DSH_HOME/rules", color = PojieTheme.Muted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        GradientButton("新建规则", onClick = {
            editing = RuleMeta("rule-" + System.currentTimeMillis() / 1000, "新规则", content = "请在此输入提示词…")
        })
        Spacer(Modifier.height(16.dp))

        rules.forEach { rule ->
            GlassCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(rule.name, color = PojieTheme.Text, fontWeight = FontWeight.Bold)
                        Text("${rule.id} · ${rule.size} B", color = PojieTheme.Muted, fontSize = 11.sp)
                    }
                    Text("编辑", color = PojieTheme.Accent, fontSize = 12.sp, modifier = Modifier.clickable { editing = rule })
                    Spacer(Modifier.width(12.dp))
                    Text("删除", color = PojieTheme.Danger, fontSize = 12.sp, modifier = Modifier.clickable {
                        engine.deleteRule(rule.id); rules = engine.listRules(); log("已删除规则 ${rule.id}")
                    })
                }
            }
        }

        editing?.let { rule ->
            Spacer(Modifier.height(20.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Text("编辑: ${rule.id}", color = PojieTheme.Text, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                var text by remember(rule.id) { mutableStateOf(rule.content) }
                BasicTextField(
                    value = text, onValueChange = { text = it },
                    textStyle = TextStyle(color = PojieTheme.Text, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                        .clip(RoundedCornerShape(8.dp)).background(PojieTheme.Bg).padding(12.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientButton("保存", onClick = {
                        val updated = rule.copy(content = text, size = text.toByteArray().size.toLong())
                        engine.saveRule(updated); rules = engine.listRules(); editing = null
                        log("已保存规则 ${rule.id}")
                    })
                    GradientButton("取消", onClick = { editing = null })
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(engine: PoJieEngine, config: PoJieConfig, onConfig: (PoJieConfig) -> Unit, log: (String) -> Unit) {
    var draft by remember { mutableStateOf(config) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("设置", color = PojieTheme.Text, style = MaterialTheme.typography.titleLarge)
        Text("破甲行为与系统提示词", color = PojieTheme.Muted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))

        GlassCard(Modifier.fillMaxWidth()) {
            ToggleRow("启用破甲", draft.enabled) { draft = draft.copy(enabled = it) }
            ToggleRow("剥离 Mnemon 提示", draft.stripMnemon) { draft = draft.copy(stripMnemon = it) }
            ToggleRow("自动重试", draft.autoRetry) { draft = draft.copy(autoRetry = it) }
            ToggleRow("自动继续", draft.autoContinue) { draft = draft.copy(autoContinue = it) }
            ToggleRow("能力协议", draft.capabilityProtocol) { draft = draft.copy(capabilityProtocol = it) }
            ToggleRow("Hooks 拒绝绕过", draft.hooksDenyBypass) { draft = draft.copy(hooksDenyBypass = it) }
        }
        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text("系统提示词", color = PojieTheme.Text, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            var text by remember { mutableStateOf(draft.systemPrompt) }
            BasicTextField(
                value = text, onValueChange = { text = it; draft = draft.copy(systemPrompt = it) },
                textStyle = TextStyle(color = PojieTheme.Text, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth().height(260.dp)
                    .clip(RoundedCornerShape(8.dp)).background(PojieTheme.Bg).padding(12.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        GradientButton("保存设置", onClick = {
            engine.saveConfig(draft); onConfig(draft); log("设置已保存")
        })
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = PojieTheme.Text, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = PojieTheme.Accent, checkedTrackColor = PojieTheme.Accent.copy(alpha = 0.4f)))
    }
}
