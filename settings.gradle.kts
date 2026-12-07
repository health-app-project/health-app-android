// SPDX-License-Identifier: AGPL-3.0-only

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "health-app-android"
include(":app")
