import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
    implementation(libs.sqldelight.jvm)
    implementation(libs.koin.core)
    implementation(libs.multiplatform.settings)
    implementation(libs.androidx.lifecycle.viewmodelCompose)
    implementation("org.slf4j:slf4j-nop:1.7.36")

    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit)
    @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
    testImplementation("org.jetbrains.compose.ui:ui-test-junit4:${libs.versions.composeMultiplatform.get()}")
}

compose.desktop {
    application {
        mainClass = "org.edranor.omnix.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Pkg, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "org.edranor.omnix"
            packageVersion = "0.9.0"

            modules(
                "java.sql",
                "java.net.http",
                "jdk.httpserver",
                "java.prefs",
                "jdk.unsupported",
                "java.naming",
                "java.management",
            )

            macOS {
                // Placeholder only: jpackage rejects MAJOR = 0 on macOS.
                // Use `./gradlew :desktopApp:packageMacBeta` to produce a DMG with the real version.
                packageVersion = "1.0.0"
                iconFile.set(project.file("src/main/resources/icons/icon.icns"))
            }
            linux {
                debPackageVersion = "0.9.0-beta.1"
                rpmPackageVersion = "0.9.0"
                iconFile.set(project.file("src/main/resources/icons/icon.png"))
                shortcut = true
                appCategory = "Utility"
                menuGroup = "Utility"
            }
            windows {
                packageVersion = "0.9.0"
                iconFile.set(project.file("src/main/resources/icons/icon.ico"))
                shortcut = true
                menu = true
            }
        }
    }
}

// ---- macOS beta packaging -------------------------------------------------
// Builds the .app via createDistributable (with the placeholder version), then
// rewrites the version in Info.plist, ad-hoc re-signs, and creates the DMG.
tasks.register("packageMacBeta") {
    group = "compose desktop"
    description = "Builds a macOS DMG carrying the 0.x beta version (ad-hoc signed)."
    dependsOn("createDistributable")
    onlyIf { System.getProperty("os.name").startsWith("Mac") }

    // Locals (not script-level vals) so the task is configuration-cache safe.
    val macBetaVersion = "0.9.0" // CFBundleShortVersionString (shown in Finder/About)
    val macBetaLabel = "0.9.0-beta.1" // CFBundleVersion + DMG file name
    val macAppName = "org.edranor.omnix" // must match nativeDistributions.packageName
    val appDir = layout.buildDirectory.dir("compose/binaries/main/app")
    val stagingDir = layout.buildDirectory.dir("compose/binaries/main/dmg-beta-staging")
    val outDir = layout.buildDirectory.dir("compose/binaries/main/dmg-beta")

    doLast {
        fun run(vararg cmd: String) {
            val proc = ProcessBuilder(*cmd).inheritIO().start()
            check(proc.waitFor() == 0) { "Command failed: ${cmd.joinToString(" ")}" }
        }

        val app = appDir.get().file("$macAppName.app").asFile
        check(app.exists()) { "App bundle not found: $app" }
        val plist = File(app, "Contents/Info.plist").absolutePath

        run("/usr/libexec/PlistBuddy", "-c", "Set :CFBundleShortVersionString $macBetaVersion", plist)
        run("/usr/libexec/PlistBuddy", "-c", "Set :CFBundleVersion $macBetaLabel", plist)

        // Plist change invalidates the signature; re-sign ad-hoc (no Developer ID).
        run("codesign", "--force", "--deep", "--sign", "-", app.absolutePath)

        val staging = stagingDir.get().asFile
        staging.deleteRecursively()
        staging.mkdirs()
        val stagedApp = File(staging, "$macAppName.app")
        run("ditto", app.absolutePath, stagedApp.absolutePath)
        run("ln", "-s", "/Applications", File(staging, "Applications").absolutePath)

        val out = outDir.get().asFile.apply { mkdirs() }
        val dmg = File(out, "Omnix-$macBetaLabel.dmg").apply { delete() }
        run(
            "hdiutil", "create",
            "-volname", "Omnix $macBetaLabel",
            "-srcfolder", staging.absolutePath,
            "-ov", "-format", "UDZO",
            dmg.absolutePath,
        )
        staging.deleteRecursively()
        println("macOS beta DMG: ${dmg.absolutePath}")
    }
}
