plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
}

subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    
    configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        filter {
            exclude("**/build/**")
            exclude("**/generated/**")
        }
    }
}

tasks.register("installGitHooks", Exec::class) {
    description = "Installs Git hooks by setting the hooksPath to .githooks"
    group = "build setup"
    commandLine("git", "config", "core.hooksPath", ".githooks")
}

// Automatically install hooks when gradle syncs/builds
tasks.matching { it.name == "prepareKotlinBuildScriptModel" || it.name == "build" }.configureEach {
    dependsOn("installGitHooks")
}

tasks.register("flushDatabase", Delete::class) {
    group = "timbrix"
    description = "Deletes the local SQLite database files to start fresh"
    delete(
        "timbrix.db",
        "desktopApp/timbrix.db",
        "desktopApp/run/timbrix.db"
    )
    doLast {
        println("✅ Database flushed!")
    }
}