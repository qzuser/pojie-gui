plugins {
    kotlin("jvm") version "2.4.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20"
    id("org.jetbrains.compose") version "1.12.2"
    kotlin("plugin.serialization") version "2.4.20"
}

group = "com.yg.pojie"
version = "1.0.0"

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(27)
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_26) }
}

tasks.withType<JavaCompile>().configureEach { options.release.set(26) }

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

tasks.jar {
    manifest { attributes["Main-Class"] = "com.yg.pojie.MainKt" }
}

tasks.test { useJUnitPlatform() }
