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
                packageVersion = "0.9.0"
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
