import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    implementation(libs.sqldelight.android)
    implementation(libs.koin.core)
    implementation(libs.multiplatform.settings)
}

val appVersion = providers.gradleProperty("omnix.version").get()
val appVersionSuffix = providers.gradleProperty("omnix.versionSuffix").orElse("").get()
val appVersionFull = "$appVersion$appVersionSuffix"

android {
    namespace = "org.edranor.omnix"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "org.edranor.omnix"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = appVersionFull
        manifestPlaceholders["appName"] = "Omnix"
    }
    flavorDimensions += "mode"
    productFlavors {
        create("full") {
            dimension = "mode"
            applicationId = "org.edranor.omnix"
            manifestPlaceholders["appName"] = "Omnix"
        }
        create("companion") {
            dimension = "mode"
            applicationId = "org.edranor.omnix.companion"
            manifestPlaceholders["appName"] = "Omnix Companion"
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}
