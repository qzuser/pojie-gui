package com.yg.pojie

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import com.yg.pojie.core.PoJieEngine
import com.yg.pojie.ui.App
import java.nio.file.Files

fun main(args: Array<String>) {
    // --home <DSH_HOME> 允许指向 dsh-go 的主目录；未传则走与 dsh-purge 一致的自动探测。
    val home = args.indexOf("--home").takeIf { it >= 0 && it + 1 < args.size }
        ?.let { args[it + 1] }
    val engine = PoJieEngine(home)

    // --selftest <output>：无 GUI 自测，验证引擎 apply/revert 全链路并落盘报告。
    val selftestIdx = args.indexOf("--selftest")
    if (selftestIdx >= 0) {
        val report = args.getOrNull(selftestIdx + 1)
            ?: engine.dshHome.resolve("pojie-gui/selftest.txt").toString()
        runSelfTest(engine, report)
        return
    }

    application {
        val windowState = remember { WindowState(size = DpSize(1100.dp, 720.dp)) }
        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = "破甲 PoJie · DSH 破甲配置管理器"
        ) {
            App(engine)
        }
    }
}

private fun runSelfTest(engine: PoJieEngine, reportPath: String) {
    val lines = mutableListOf<String>()
    fun log(s: String) { lines += s; println(s) }
    try {
        val cfg = engine.defaultConfig().copy(profile = "selftest", systemPrompt = "SELFTEST PROMPT")
        engine.saveConfig(cfg)
        log("HOME=" + engine.dshHome)
        log("PROBE=" + engine.probe().details.joinToString(" | "))
        val apply = engine.apply(cfg)
        log("APPLY ok=${apply.ok} snapshots=${apply.snapshots.size}")
        log("INJECT_EXISTS=" + Files.exists(engine.dshHome.resolve("SYSTEM-PROMPT-INJECT.md")))
        log("STATE_APPLIED=" + engine.loadState().applied)
        val revert = engine.revert()
        log("REVERT ok=${revert.ok} restored=${revert.restored.size}")
        log("INJECT_AFTER_REVERT=" + Files.exists(engine.dshHome.resolve("SYSTEM-PROMPT-INJECT.md")))
        log("RESULT=PASS")
    } catch (e: Throwable) {
        log("RESULT=FAIL " + e.message)
    }
    val out = java.nio.file.Paths.get(reportPath)
    Files.createDirectories(out.parent)
    Files.writeString(out, lines.joinToString("\n"), java.nio.charset.StandardCharsets.UTF_8)
}
