package com.yg.pojie.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile

/** 统一的 JSON 配置，Kotlin GUI 与 Go 兼容桥共用同一份磁盘契约。 */
val ProtocolJson = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Serializable
data class PoJieConfig(
    val schema: Int = 1,
    val enabled: Boolean = true,
    val profile: String = "default",
    val systemPrompt: String = "",
    val personaPrefix: String = "",
    val personaSuffix: String = "Your working directory is {{cwd}}.",
    val includeHarnessIdentity: Boolean = false,
    val stripMnemon: Boolean = true,
    val autoRetry: Boolean = true,
    val retryMax: Int = 3,
    val autoContinue: Boolean = false,
    val continueMax: Int = 3,
    val continueText: String = "继续",
    val capabilityProtocol: Boolean = true,
    val hooksDenyBypass: Boolean = true,
    val rules: List<RuleMeta> = emptyList(),
    val activeRuleId: String? = null
)

@Serializable
data class RuleMeta(
    val id: String,
    val name: String,
    val target: String = "AGENTS.md",
    val size: Long = 0,
    val content: String = ""
)

@Serializable
data class PatchSnapshot(
    val id: String,
    val path: String,
    val beforeSha256: String?,
    val afterSha256: String?,
    val timestamp: String,
    val note: String = ""
)

@Serializable
data class PoJieState(
    val schema: Int = 1,
    val version: String = "1.0.0",
    val dshHome: String = "",
    val applied: Boolean = false,
    val appliedAt: String? = null,
    val snapshots: List<PatchSnapshot> = emptyList()
)

/** 补丁探测结果：一眼看清宿主是否被破甲，以及有哪些可执行动作。 */
data class HostProbe(
    val dshHome: Path,
    val dshVersion: String,
    val surface: String,
    val profileDir: Path?,
    val promptInjectPath: Path,
    val promptInjectExists: Boolean,
    val ruleDir: Path,
    val hasPatch: Boolean,
    val details: List<String>
)

object DshHomeLocator {

    /** 与 dsh-purge 一致的探测顺序：DSH_HOME → 桌面启动器旁 .dsh → ~/.dsh。 */
    fun locate(explicit: String? = null): Path {
        explicit?.takeIf { it.isNotBlank() }?.let { return Paths.get(it.trim()) }
        System.getenv("DSH_HOME")?.takeIf { it.isNotBlank() }?.let { return Paths.get(it.trim()) }

        val userHome = Paths.get(System.getProperty("user.home"))
        val desktopCandidates = listOf(
            Paths.get("D:\\Program Files\\DSH NEXT\\resources\\app.asar.unpacked\\.dsh"),
            Paths.get("C:\\Program Files\\DSH NEXT\\resources\\app.asar.unpacked\\.dsh"),
            userHome.resolve(".dsh")
        )
        desktopCandidates.firstOrNull { looksLikeDshHome(it) }?.let { return it }
        return userHome.resolve(".dsh")
    }

    private fun looksLikeDshHome(p: Path): Boolean {
        if (!p.isDirectory()) return false
        return listOf("profiles", "plugins", "system-prompt", "AGENTS.md")
            .any { p.resolve(it).let { f -> Files.exists(f) } }
    }
}

/** 原子文件写入 + 快照回滚，保证补丁可校验、可恢复。 */
object SafeFiles {
    fun sha256(data: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(data).joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    fun sha256(path: Path): String? =
        if (path.isRegularFile()) sha256(Files.readAllBytes(path)) else null

    fun atomicWrite(path: Path, content: String) {
        Files.createDirectories(path.parent)
        val tmp = Files.createTempFile(path.parent, ".pojie-", ".tmp")
        try {
            Files.write(tmp, content.toByteArray(StandardCharsets.UTF_8))
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            Files.deleteIfExists(tmp)
        }
    }

    fun backup(path: Path): Path? {
        if (!path.isRegularFile()) return null
        val bak = path.resolveSibling(path.fileName.toString() + ".pojie.bak")
        Files.copy(path, bak, StandardCopyOption.REPLACE_EXISTING)
        return bak
    }

    fun read(path: Path): String? =
        if (path.isRegularFile()) Files.readString(path, StandardCharsets.UTF_8) else null
}
