package com.yg.pojie.core

import java.nio.file.Files
import kotlin.io.path.isRegularFile
import kotlin.test.*

class EngineTest {

    private fun tempHome(): java.nio.file.Path =
        Files.createTempDirectory("pojie-test-")

    @Test
    fun `probe detects home and initial state`() {
        val home = tempHome()
        Files.createDirectory(home.resolve("profiles"))
        Files.createDirectory(home.resolve("profiles").resolve("desktop"))
        val engine = PoJieEngine(home.toString())
        val probe = engine.probe()
        assertEquals(home, probe.dshHome)
        assertEquals("desktop", probe.surface)
        assertFalse(probe.hasPatch)
    }

    @Test
    fun `apply writes prompt injection and state then revert restores`() {
        val home = tempHome()
        val engine = PoJieEngine(home.toString())
        val cfg = engine.defaultConfig().copy(
            systemPrompt = "TEST PROMPT",
            profile = "test"
        )
        engine.saveConfig(cfg)

        val result = engine.apply(cfg)
        assertTrue(result.ok)
        assertEquals(1, result.snapshots.size)
        assertTrue(engine.probe().hasPatch)

        val written = Files.readString(home.resolve("SYSTEM-PROMPT-INJECT.md"))
        assertTrue(written.contains("TEST PROMPT"))
        assertTrue(engine.loadState().applied)

        val reverted = engine.revert()
        assertTrue(reverted.ok)
        assertFalse(Files.exists(home.resolve("SYSTEM-PROMPT-INJECT.md")))
        assertFalse(engine.loadState().applied)
    }

    @Test
    fun `config json is interoperable with go bridge fields`() {
        val home = tempHome()
        val engine = PoJieEngine(home.toString())
        val cfg = engine.defaultConfig().copy(enabled = true, profile = "dsh-go", systemPrompt = "BRIDGE TEST")
        engine.saveConfig(cfg)
        val raw = Files.readString(home.resolve("pojie-gui/config.json"))
        assertTrue(raw.contains("\"profile\" : \"dsh-go\"") || raw.contains("\"profile\": \"dsh-go\""))
        assertTrue(raw.contains("BRIDGE TEST"))
        // Round-trip：Go 桥读取的字段在 JSON 中必须存在
        listOf("systemPrompt", "enabled", "personaPrefix", "personaSuffix", "capabilityProtocol")
            .forEach { assertTrue(raw.contains("\"$it\""), "missing field $it") }
    }

    @Test
    fun `rules can be saved listed and deleted`() {
        val home = tempHome()
        val engine = PoJieEngine(home.toString())
        engine.saveRule(RuleMeta("alpha", "Alpha 规则", content = "hello"))
        engine.saveRule(RuleMeta("beta", "Beta 规则", content = "world"))
        val rules = engine.listRules()
        assertEquals(2, rules.size)
        assertEquals("alpha", rules[0].id)
        assertTrue(engine.deleteRule("alpha"))
        assertEquals(1, engine.listRules().size)
    }
}
