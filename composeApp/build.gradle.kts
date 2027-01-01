import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.kotlinPowerAssert)
}

kotlin {
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.filekit.core)
            implementation(libs.filekit.compose)
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
            implementation(libs.ksoup)
            implementation(libs.okio)
            implementation(libs.kmp.zip)
            implementation(libs.kmp.zip.okio)
            implementation(libs.kmp.zip.kotlinx)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)
        }
    }
}


compose.desktop {
    application {
        mainClass = "de.ktdevelopment.musetobeat.MainKt"


        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "musetobeat"
            packageVersion = providers.gradleProperty("packageVersion").orElse("1.0.0").get()
            macOS {
                iconFile.set(project.file("src/jvmMain/composeResources/files/musetobeat_icon.icns"))
            }
        }
    }
}

// Convenience task: builds the macOS .dmg installer (via the Compose Desktop plugin)
// and copies the result into build/dist/.
// Usage: ./gradlew dmg
val dmg by tasks.registering(Copy::class) {
    group = "distribution"
    description = "Builds the macOS .dmg installer and copies it to build/dist."
    dependsOn(":composeApp:packageDmg")
    from(layout.buildDirectory.dir("compose/binaries/main/dmg")) {
        include("**/*.dmg")
    }
    into(layout.buildDirectory.dir("dist"))
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

@OptIn(ExperimentalKotlinGradlePluginApi::class)
powerAssert {
    functions = listOf("kotlin.assert", "kotlin.test.assertTrue", "kotlin.test.assertEquals", "kotlin.test.assertNull")
    includedSourceSets = listOf("jvmTest")
}
