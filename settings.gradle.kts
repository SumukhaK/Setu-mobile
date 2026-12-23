pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "setu-mobile"

include(":app")
include(":core:readiness")
include(":core:setu")
include(":feature:setup")
include(":feature:host")
include(":feature:managed")
include(":feature:settings")
