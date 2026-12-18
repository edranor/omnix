import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractNotarizationTask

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

val appVersion = providers.gradleProperty("omnix.version").get()
val appVersionSuffix = providers.gradleProperty("omnix.versionSuffix").orElse("").get()
val appVersionFull = "$appVersion$appVersionSuffix"

val macSignIdentity =
    providers.gradleProperty("omnix.macos.signIdentity")
        .orElse(providers.environmentVariable("OMNIX_MACOS_SIGN_IDENTITY"))
val macAppleId =
    providers.gradleProperty("omnix.macos.appleId")
        .orElse(providers.environmentVariable("OMNIX_MACOS_APPLE_ID"))
val macApplePassword =
    providers.gradleProperty("omnix.macos.applePassword")
        .orElse(providers.environmentVariable("OMNIX_MACOS_APPLE_PASSWORD"))
val macTeamId =
    providers.gradleProperty("omnix.macos.teamId")
        .orElse(providers.environmentVariable("OMNIX_MACOS_TEAM_ID"))

compose.desktop {
    application {
        mainClass = "org.edranor.omnix.MainKt"
        jvmArgs("-Dapple.awt.application.name=Omnix")

        buildTypes.release.proguard {
            isEnabled.set(false)
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Pkg, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "Omnix"
            packageVersion = appVersion
            description = "Omnix Cross-Platform Collection Manager"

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
                bundleID = "org.edranor.omnix"
                dockName = "Omnix"
                // Placeholder only while MAJOR = 0: jpackage rejects MAJOR = 0 on macOS.
                // Use `./gradlew :desktopApp:packageMacBeta` to produce a DMG with the real version.
                packageVersion = if (appVersion.startsWith("0.")) "1.0.0" else appVersion
                iconFile.set(project.file("src/main/resources/icons/icon.icns"))

                // Optional Developer ID signing & notarization (set via ~/.gradle/gradle.properties, -P, or env vars).
                // When unset, builds remain unsigned so local/open-source builds work without Apple credentials.
                signing {
                    sign.set(macSignIdentity.map { it.isNotBlank() }.orElse(false))
                    identity.set(macSignIdentity)
                }
                notarization {
                    appleID.set(macAppleId)
                    password.set(macApplePassword)
                    teamID.set(macTeamId)
                }
            }
            linux {
                packageName = "omnix"
                debPackageVersion = appVersionFull
                rpmPackageVersion = appVersion
                iconFile.set(project.file("src/main/resources/icons/icon.png"))
                shortcut = true
                appCategory = "Utility"
                menuGroup = "Utility"
            }
            windows {
                packageVersion = appVersion
                upgradeUuid = "1895ab43-f0c3-4a1e-9ab7-ac839ceee0ac"
                iconFile.set(project.file("src/main/resources/icons/icon.ico"))
                shortcut = true
                menu = true
            }
        }
    }
}

tasks.withType<AbstractNotarizationTask>().configureEach {
    notCompatibleWithConfigurationCache(
        "Compose Desktop MacOSNotarizationSettings.ascProvider throws during configuration cache serialization",
    )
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
    val macBetaVersion = appVersion // CFBundleShortVersionString (shown in Finder/About)
    val macBetaLabel = appVersionFull // CFBundleVersion + DMG file name
    val macAppName = "Omnix" // must match nativeDistributions.packageName
    val appDir = layout.buildDirectory.dir("compose/binaries/main/app")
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

        val out = outDir.get().asFile.apply { mkdirs() }
        val dmg = File(out, "Omnix-$macBetaLabel.dmg").apply { delete() }
        run(
            "hdiutil", "create",
            "-volname", "Omnix $macBetaLabel",
            "-srcfolder", app.absolutePath,
            "-ov", "-format", "UDZO",
            dmg.absolutePath,
        )
        println("macOS beta DMG: ${dmg.absolutePath}")
    }
}
