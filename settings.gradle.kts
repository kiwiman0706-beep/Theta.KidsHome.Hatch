pluginManagement {
    repositories {
        google()
        // Maven Central の Google ミラー（Central が 429 の とき も とれる）
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Maven Central の Google ミラー（Central が 429 の とき も とれる）
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}
rootProject.name = "KidsHome"
include(":app")
