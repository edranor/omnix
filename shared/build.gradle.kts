plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.dokka)
    jacoco
}

val appVersion = providers.gradleProperty("omnix.version").get()
val appVersionSuffix = providers.gradleProperty("omnix.versionSuffix").orElse("").get()
val appVersionFull = "$appVersion$appVersionSuffix"

val generateBuildVersion by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/omnixVersion/kotlin")
    val version = appVersionFull
    inputs.property("version", version)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("org/edranor/omnix/core/BuildVersion.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            "package org.edranor.omnix.core\n\n" +
                "internal object BuildVersion {\n" +
                "    const val VERSION = \"$version\"\n" +
                "}\n",
        )
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xexpect-actual-classes",
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
        )
    }

    android {
        namespace = "org.edranor.omnix.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            binaryOption("bundleId", "org.edranor.omnix.shared")
            // Required to link the system SQLite library used by SQLDelight's NativeSqliteDriver.
            // Without this, Xcode reports: Undefined symbol: _sqlite3_bind_blob
            linkerOpts("-lsqlite3")
        }
    }

    jvm()

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.androidx.activity.compose)
            implementation(libs.sqldelight.android)
            implementation(libs.ktor.client.okhttp)
            implementation("com.google.zxing:core:3.5.3")
        }
        commonMain {
            kotlin.srcDir(generateBuildVersion)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.sqldelight.coroutines)
            implementation(libs.kotlinx.serialization.json)
            implementation("sh.calvin.reorderable:reorderable:2.5.1")
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.multiplatform.settings)
            implementation(libs.multiplatform.settings.coroutines)
            implementation(libs.kamel.image)
            implementation(libs.quickjs.kt)
            implementation(libs.ktor.client.core)
        }
        val jvmMain by getting {
            dependencies {
                implementation(libs.sqldelight.jvm)
                implementation("com.google.zxing:core:3.5.3")
                implementation(libs.pdfbox)
                implementation(libs.ktor.client.okhttp)
            }
        }
        val jvmTest by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
                implementation("org.jetbrains.compose.ui:ui-test-junit4:${libs.versions.composeMultiplatform.get()}")
            }
        }
        val iosMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.sqldelight.native)
                implementation(libs.ktor.client.darwin)
            }
        }
        val iosArm64Main by getting { dependsOn(iosMain) }
        val iosSimulatorArm64Main by getting { dependsOn(iosMain) }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.multiplatform.settings.test)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

sqldelight {
    databases {
        create("OmnixDatabase") {
            packageName.set("org.edranor.omnix.database")
            dialect("app.cash.sqldelight:sqlite-3-38-dialect:${libs.versions.sqldelight.get()}")
        }
    }
}

tasks.named<Test>("jvmTest") {
    extensions.configure<JacocoTaskExtension> {
        excludes =
            listOf(
                "org.edranor.omnix.feature.reports.ui.components.PageVisualPreview*",
            )
    }
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn(tasks.named("jvmTest"))
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("classes/kotlin/jvm/main")) {
            exclude("**/*Test*.*")
            exclude("**/PageVisualPreview*")
        },
    )
    sourceDirectories.setFrom(files("src/commonMain/kotlin", "src/jvmMain/kotlin"))
    executionData.setFrom(files(layout.buildDirectory.file("jacoco/jvmTest.exec")))
}
