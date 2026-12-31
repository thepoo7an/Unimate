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
    // Tesseract4Android (offline OCR for the photo scanner) is published on JitPack only.
    maven {
      url = uri("https://jitpack.io")
      content { includeGroup("cz.adaptech.tesseract4android") }
    }
  }
}

rootProject.name = "UniMate"

include(":app")
