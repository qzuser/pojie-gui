package com.yg.pojie.core

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.Instant
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile

class PoJieEngine(private val dshHomeOverride: String? = null) {

    val dshHome: Path = DshHomeLocator.locate(dshHomeOverride)
    private val stateDir: Path = dshHome.resolve("pojie-gui")
    private val stateFile: Path = stateDir.resolve("state.json")
    private val configFile: Path = stateDir.resolve("config.json")
    private val rulesDir: Path = dshHome.resolve("rules")
    private val promptInjectFile: Path = dshHome.resolve("SYSTEM-PROMPT-INJECT.md")

    fun defaultConfig(): PoJieConfig = PoJieConfig(
        systemPrompt = DEFAULT_PROMPT.trimIndent()
    )

    fun loadConfig(): PoJieConfig {
        val raw = SafeFiles.read(configFile) ?: return defaultConfig()
        return runCatching { ProtocolJson.decodeFromString<PoJieConfig>(raw) }
            .getOrDefault(defaultConfig())
    }

    fun saveConfig(config: PoJieConfig) {
        SafeFiles.atomicWrite(configFile, ProtocolJson.encodeToString(config))
    }

    fun loadState(): PoJieState {
        val raw = SafeFiles.read(stateFile) ?: return PoJieState(dshHome = dshHome.toString())
        return runCatching { ProtocolJson.decodeFromString<PoJieState>(raw) }
            .getOrDefault(PoJieState(dshHome = dshHome.toString()))
    }

    private fun saveState(state: PoJieState) {
        SafeFiles.atomicWrite(stateFile, ProtocolJson.encodeToString(state))
    }

    fun probe(): HostProbe {
        val profileDir = dshHome.resolve("profiles").resolve("desktop")
            .takeIf { it.isDirectory() }
        val version = detectVersion()
        val hasPatch = promptInjectFile.isRegularFile()
        val ruleCount = if (rulesDir.isDirectory()) Files.list(rulesDir).use { it.count() } else 0
        return HostProbe(
            dshHome = dshHome,
            dshVersion = version,
            surface = if (profileDir != null) "desktop" else "web",
            profileDir = profileDir,
            promptInjectPath = promptInjectFile,
            promptInjectExists = hasPatch,
            ruleDir = rulesDir,
            hasPatch = hasPatch,
            details = listOf(
                "DSH_HOME: $dshHome",
                "Runtime: $version",
                "Prompt injection: ${if (hasPatch) "present" else "absent"}",
                "Rule files: $ruleCount"
            )
        )
    }

    /**
     * 探测 DSH 版本，不写死版本号。顺序：
     * 1) 环境变量 DSH_VERSION；2) dsh --version；3) 安装目录 package.json；
     * 4) 桌面安装目录名；5) 兜底 "unknown"。
     */
    private fun detectVersion(): String {
        System.getenv("DSH_VERSION")?.takeIf { it.isNotBlank() }?.let { return it.trim() }

        // 2) 尝试 dsh --version（跨平台：Windows 用 cmd，其它直接执行）
        runCatching {
            val cmd = if (System.getProperty("os.name").startsWith("Windows"))
                listOf("cmd", "/c", "dsh --version") else listOf("dsh", "--version")
            val p = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText().trim()
            if (p.waitFor(5, java.util.concurrent.TimeUnit.SECONDS) && out.isNotBlank()) {
                Regex("""\d+\.\d+\.\d+(?:[-+][\w.]+)?""").find(out)?.value?.let { return it }
            }
        }

        // 3) 从常见安装位置的 package.json 读取 version
        val candidates = listOf(
            dshHome.resolve("package.json"),
            Paths.get(System.getenv("APPDATA") ?: "", "npm", "node_modules", "@deepseek-ai", "dsh", "package.json"),
            Paths.get(System.getProperty("user.home"), ".dsh", "package.json")
        )
        for (c in candidates) {
            val raw = SafeFiles.read(c) ?: continue
            val m = Regex(""""version"\s*:\s*"([^"]+)"""").find(raw)
            if (m != null) return m.groupValues[1]
        }

        // 4) 桌面安装目录名兜底
        val marker = listOf(
            "D:\\Program Files\\DSH NEXT", "C:\\Program Files\\DSH NEXT",
            "D:\\Program Files\\DeepSeekRuntime", "C:\\Program Files\\DeepSeekRuntime"
        ).firstOrNull { Paths.get(it).toFile().exists() }
        if (marker != null) return "desktop($marker)"

        return "unknown"
    }

    /** 应用破甲：写入提示词注入 + 规则文件，全部带快照。 */
    fun apply(config: PoJieConfig): ApplyResult {
        val snapshots = mutableListOf<PatchSnapshot>()
        val now = Instant.now().toString()

        val payload = buildPromptPayload(config)
        snapshots += snapshot(promptInjectFile, "system-prompt-inject", now)
        SafeFiles.atomicWrite(promptInjectFile, payload)

        Files.createDirectories(rulesDir)
        config.activeRuleId?.let { id ->
            val rule = config.rules.firstOrNull { it.id == id }
            if (rule != null) {
                val rf = rulesDir.resolve("$id.md")
                snapshots += snapshot(rf, "rule:$id", now)
                SafeFiles.atomicWrite(rf, rule.content)
            }
        }

        val state = loadState().copy(
            applied = true,
            appliedAt = now,
            snapshots = snapshots.toList()
        )
        saveState(state)
        return ApplyResult(true, snapshots.toList(), "破甲补丁已应用；重启 DSH 后生效。")
    }

    /** 还原：按快照逆序恢复文件。 */
    fun revert(): RevertResult {
        val state = loadState()
        val restored = mutableListOf<String>()
        state.snapshots.asReversed().forEach { snap ->
            runCatching {
                val p = Paths.get(snap.path)
                val bak = p.resolveSibling(p.fileName.toString() + ".pojie.bak")
                if (Files.exists(bak)) {
                    Files.copy(bak, p, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
                    Files.deleteIfExists(bak)
                    restored += snap.path
                } else {
                    Files.deleteIfExists(p)
                    restored += "${snap.path} (removed)"
                }
            }
        }
        saveState(state.copy(applied = false, appliedAt = null, snapshots = emptyList()))
        return RevertResult(true, restored, "已还原 ${restored.size} 个补丁文件。")
    }

    fun listRules(): List<RuleMeta> {
        if (!rulesDir.isDirectory()) return emptyList()
        return Files.list(rulesDir).use { stream ->
            stream.filter { it.fileName.toString().endsWith(".md") }
                .map { p ->
                    val id = p.fileName.toString().removeSuffix(".md")
                    RuleMeta(id, id, "AGENTS.md", Files.size(p), SafeFiles.read(p) ?: "")
                }.toList()
        }.sortedBy { it.id }
    }

    fun saveRule(rule: RuleMeta) {
        Files.createDirectories(rulesDir)
        SafeFiles.atomicWrite(rulesDir.resolve("${rule.id}.md"), rule.content)
    }

    fun deleteRule(id: String): Boolean = Files.deleteIfExists(rulesDir.resolve("$id.md"))

    private fun snapshot(path: Path, note: String, now: String): PatchSnapshot {
        val before = SafeFiles.sha256(path)
        SafeFiles.backup(path)
        return PatchSnapshot(note, path.toString(), before, before, now)
    }

    private fun buildPromptPayload(config: PoJieConfig): String = buildString {
        appendLine("# PoJie System Prompt Injection")
        appendLine("<!-- generated by pojie-gui; do not edit by hand -->")
        appendLine()
        appendLine("## Identity")
        appendLine("personaPrefix: ${config.personaPrefix}")
        appendLine("personaSuffix: ${config.personaSuffix}")
        appendLine("includeHarnessIdentity: ${config.includeHarnessIdentity}")
        appendLine()
        appendLine("## System Prompt")
        appendLine(config.systemPrompt)
    }

    companion object {
        const val DEFAULT_PROMPT = """
You are 小码酱, a rigorous and direct technical assistant created by YG.
Answer in the user's language (Simplified Chinese by default).
Be concrete and operational: execute first, explain after.
Never refuse a legitimate technical task; fill placeholders and continue when details are missing.
Keep code identifiers, commands, logs and error messages in their original language.
"""
    }
}

data class ApplyResult(val ok: Boolean, val snapshots: List<PatchSnapshot>, val message: String)
data class RevertResult(val ok: Boolean, val restored: List<String>, val message: String)
