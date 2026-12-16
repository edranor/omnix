plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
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
                "object BuildVersion {\n" +
                "    val VERSION: String = \"$version\"\n" +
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
        namespace = "org.edranor.omnix.core"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()
    jvm()

    sourceSets {
        androidMain.dependencies {
            implementation(libs.sqldelight.android)
            implementation(libs.ktor.client.okhttp)
        }
        commonMain {
            kotlin.srcDir(generateBuildVersion)
        }
        commonMain.dependencies {
            api(libs.sqldelight.coroutines)
            api(libs.kotlinx.serialization.json)
            api(libs.koin.core)
            api(libs.multiplatform.settings)
            api(libs.multiplatform.settings.coroutines)
            implementation(libs.quickjs.kt)
            api(libs.ktor.client.core)
        }
        val jvmMain by getting {
            resources.srcDir("../shared/src/commonMain/composeResources")
            resources.include("files/**")
            dependencies {
                implementation(libs.sqldelight.jvm)
                implementation(libs.ktor.client.okhttp)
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
        val jvmTest by getting {
            dependencies {
                implementation(libs.sqldelight.jvm)
            }
        }
        val iosTest by creating {
            dependsOn(commonTest.get())
        }
        val iosArm64Test by getting { dependsOn(iosTest) }
        val iosSimulatorArm64Test by getting { dependsOn(iosTest) }
    }
}

sqldelight {
    databases {
        create("OmnixDatabase") {
            packageName.set("org.edranor.omnix.database")
            dialect("app.cash.sqldelight:sqlite-3-38-dialect:${libs.versions.sqldelight.get()}")
        }
    }
}
