pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Lumi"

include(":app")
include(":core:common")
include(":core:designsystem")
include(":domain")
include(":data")
include(":features:home")
include(":features:cycle")
include(":features:nourish")
include(":features:care")
include(":features:lumi")
include(":features:onboarding")
