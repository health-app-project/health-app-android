// SPDX-License-Identifier: AGPL-3.0-only

import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.detekt")
}

android {
    namespace = "io.github.healthappproject"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.healthappproject"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        lintConfig = rootProject.file("config/lint/lint.xml")
        warningsAsErrors = true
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
}
