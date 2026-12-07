// SPDX-License-Identifier: AGPL-3.0-only

// Static analysis and formatting with detekt and its ktlint rules, configured in
// config/detekt/detekt.yml on top of detekt's defaults. Part of `check`.

import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.FailOnSeverity

plugins {
    id("dev.detekt")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    basePath.set(rootProject.layout.projectDirectory)
    source.setFrom("src", "build.gradle.kts")
    failOnSeverity.set(FailOnSeverity.Warning)
}

// Every additional Detekt task analyses a source set or build variant with type resolution.
tasks.named("check") {
    dependsOn(tasks.withType<Detekt>())
}

val libs = the<VersionCatalogsExtension>().named("libs")

dependencies {
    detektPlugins(libs.findLibrary("detekt-ktlintWrapper").get())
}
