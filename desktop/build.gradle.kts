import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.4.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20"
    id("org.jetbrains.compose") version "1.12.2"
    kotlin("plugin.serialization") version "2.4.20"
}

group = "com.yg.pojie"
version = "1.0.0"

// ── 跨机器工具链自适应 ──────────────────────────────────────────────────
// 不写死 JDK 路径/版本：Gradle 用运行它的 JVM（由 JAVA_HOME 或系统 PATH 决定），
// 因此 JDK 21 / 25 / 27 都能构建。字节码固定为 21，Kotlin 2.4 完全支持。
// 若想强制某个版本，设置环境变量 JAVA_HOME 指向对应 JDK 即可。
kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
}
tasks.withType<JavaCompile>().configureEach { options.release.set(21) }

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    testImplementation(kotlin("test"))
}

compose.desktop {
    application {
        mainClass = "com.yg.pojie.MainKt"
        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe)
            packageName = "pojie-gui"
            packageVersion = "1.0.0"
            vendor = "YG"
            description = "PoJie - DSH break-armor plugin with modern GUI"
        }
    }
}

tasks.jar { manifest { attributes["Main-Class"] = "com.yg.pojie.MainKt" } }
tasks.test { useJUnitPlatform() }
