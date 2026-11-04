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

rootProject.name = "YuiPeachy"
include(":app")

// Спільна дизайн-бібліотека (git submodule). Зміни палітри/кнопок робляться один раз у yui-design.
includeBuild("yui-design")
