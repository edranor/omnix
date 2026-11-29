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
    alias(libs.plugins.kover) apply false
}

subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
        exclude { it.file.absolutePath.contains("/build/") }
        config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
        baseline.set(file("$rootDir/config/detekt/baseline.xml"))
        setSource(files(projectDir))
        include("**/*.kt")
        include("**/*.kts")
        exclude("**/resources/**")
        exclude("**/build/**")
    }
    tasks.withType<io.gitlab.arturbosch.detekt.DetektCreateBaselineTask>().configureEach {
        exclude { it.file.absolutePath.contains("/build/") }
        baseline.set(file("$rootDir/config/detekt/baseline.xml"))
        setSource(files(projectDir))
        include("**/*.kt")
        include("**/*.kts")
        exclude("**/resources/**")
        exclude("**/build/**")
    }
}

tasks.register("installGitHooks", Exec::class) {
    description = "Installs Git hooks by setting the hooksPath to .githooks"
    group = "build setup"
    onlyIf { rootProject.file(".git").exists() }
    commandLine("git", "config", "core.hooksPath", ".githooks")
}

// Automatically install hooks when gradle syncs/builds
tasks.matching { it.name == "prepareKotlinBuildScriptModel" || it.name == "build" }.configureEach {
    dependsOn("installGitHooks")
}

tasks.register("flushDatabase", Delete::class) {
    group = "omnix"
    description = "Deletes the local SQLite database files to start fresh"
    delete(
        "omnix.db",
        "desktopApp/omnix.db",
        "desktopApp/run/omnix.db"
    )
    doLast {
        println("✅ Database flushed!")
    }
}
tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}
