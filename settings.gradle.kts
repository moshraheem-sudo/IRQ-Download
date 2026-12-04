pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    maven { url = uri("https://maven.mozilla.org/maven2/") }
  }
}

rootProject.name = "IRQ Browser"

include(":app")
include(":browser-core")
include(":browser-ui")
include(":authentication")
include(":url-detector")
include(":video-metadata")
include(":download-bridge")
include(":local-storage")
