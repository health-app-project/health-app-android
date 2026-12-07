// SPDX-License-Identifier: AGPL-3.0-only

plugins {
    base
    id("app.detekt")
}

detekt {
    source.setFrom(
        "buildSrc/src",
        "buildSrc/build.gradle.kts",
        "buildSrc/settings.gradle.kts",
        "build.gradle.kts",
        "settings.gradle.kts",
    )
}
