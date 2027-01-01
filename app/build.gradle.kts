// SPDX-License-Identifier: AGPL-3.0-only

import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.detekt")
}

val healthCoreAbis = listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
val appVersion = "0.1.0"

android {
    namespace = "io.github.healthappproject"
    compileSdk = 37
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "io.github.healthappproject"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = appVersion
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        resValue("string", "app_version", appVersion)
        ndk.abiFilters.addAll(healthCoreAbis)
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        resValues = true
    }

    lint {
        lintConfig = rootProject.file("config/lint/lint.xml")
        warningsAsErrors = true
    }

    packaging {
        // The JNA AAR also contains legacy ABIs that the pinned NDK cannot strip.
        jniLibs.excludes.addAll(listOf("armeabi", "mips", "mips64").map { "**/$it/libjnidispatch.so" })
    }

    sourceSets.named("main") {
        kotlin.directories += "../design/generated/compose"
        res.directories += "../design/generated/android-res"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
    }
}

val designTokens = rootProject.layout.projectDirectory.file("design/tokens.json")
val generatedTokens = rootProject.layout.projectDirectory.dir("design/generated")

tasks.register<GenerateDesignTokens>("generateDesignTokens") {
    description = "Regenerates the Compose tokens and window colors from design/tokens.json."
    tokensFile.set(designTokens)
    outputDirectory.set(generatedTokens)
}

val checkDesignTokens = tasks.register<CheckDesignTokens>("checkDesignTokens") {
    description = "Checks that the generated files match design/tokens.json."
    tokensFile.set(designTokens)
    generatedDirectory.set(generatedTokens)
}

tasks.named("check") { dependsOn(checkDesignTokens) }

androidComponents {
    beforeVariants(selector().withBuildType("release")) { variant ->
        variant.enable = false
    }

    onVariants { variant ->
        val core = rootProject.layout.projectDirectory.dir("health-core")
        val buildCore = tasks.register<BuildHealthCore>("buildHealthCore") {
            description = "Builds the Android libraries and generates the Kotlin bindings for health-core."
            coreDirectory.set(core)
            coreSources.from(
                core.asFileTree.matching {
                    include("Cargo.lock", "**/Cargo.toml", "rust-toolchain.toml", "**/src/**", "**/build.rs")
                },
            )
            ndkDirectory.set(androidComponents.sdkComponents.ndkDirectory)
            architectures.set(healthCoreAbis)
            cargoTargetDirectory.set(layout.buildDirectory.dir("health-core/${variant.name}/cargo"))
        }
        requireNotNull(variant.sources.kotlin).addGeneratedSourceDirectory(buildCore, BuildHealthCore::kotlinBindings)
        requireNotNull(variant.sources.jniLibs).addGeneratedSourceDirectory(buildCore, BuildHealthCore::nativeLibraries)

        val checkManifestPrivacy = tasks.register<CheckManifestPrivacy>("checkManifestPrivacy") {
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        }
        tasks.named("check") { dependsOn(checkManifestPrivacy) }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.androidx.healthConnect)
    implementation(variantOf(libs.jna) { artifactType("aar") })
    androidTestImplementation(libs.androidx.testRunner)
}
