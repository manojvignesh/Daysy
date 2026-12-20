plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain(21)
}

fun resolveVersionName(): String {
    val envVersion = System.getenv("DAYSY_VERSION_NAME")?.trim()?.removePrefix("v")
    if (!envVersion.isNullOrBlank()) return envVersion
    val propVersion = (project.findProperty("versionName") as? String)?.trim()?.removePrefix("v")
    if (!propVersion.isNullOrBlank()) return propVersion
    return runCatching {
        val process = ProcessBuilder("git", "describe", "--tags", "--abbrev=0", "--match", "v[0-9]*.[0-9]*.[0-9]*")
            .directory(rootDir)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText().trim()
        if (process.waitFor() == 0 && output.isNotBlank()) output.removePrefix("v") else null
    }.getOrNull() ?: "0.1.0"
}

fun versionCodeFromName(name: String): Int {
    val envCode = System.getenv("DAYSY_VERSION_CODE")?.trim()?.toIntOrNull()
    if (envCode != null) return envCode
    val propCode = (project.findProperty("versionCode") as? String)?.trim()?.toIntOrNull()
    if (propCode != null) return propCode
    val parts = name.split(".")
    val major = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val patch = parts.getOrNull(2)?.takeWhile { it.isDigit() }?.toIntOrNull() ?: 0
    return (major * 10000) + (minor * 100) + patch
}

val resolvedVersionName = resolveVersionName()
val resolvedVersionCode = versionCodeFromName(resolvedVersionName)

android {
    namespace = "com.daysy.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.manojvignesh.daysy"
        minSdk = 26
        targetSdk = 36
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        val keystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
        if (!keystorePath.isNullOrBlank() && file(keystorePath).exists()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            val releaseSigning = signingConfigs.findByName("release")
            if (releaseSigning != null) {
                signingConfig = releaseSigning
            }
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.kotlin.test)
}
