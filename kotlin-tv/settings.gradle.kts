pluginManagement {
    repositories {
        // 国内镜像优先（同步略有延迟，命中不到时自动回落到官方源）
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        google(); mavenCentral(); gradlePluginPortal()
    }

    // Kotlin 2.4.x 的元数据需要 R8 9.1.29 或更高版本。
    // R8 官方预构建 Maven 仓库托管在 Google Cloud Storage。
    // AGP 8.11 自带的 R8 较旧，因此显式替换。
    buildscript {
        repositories {
            maven { url = uri("https://maven.aliyun.com/repository/public") }
            mavenCentral()
            maven {
                url = uri("https://storage.googleapis.com/r8-releases/raw")
            }
        }
        dependencies {
            classpath("com.android.tools:r8:9.1.29")
        }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        google(); mavenCentral()
    }
}
rootProject.name = "HongguoTVNative"
include(":playback-api", ":playback-media", ":core", ":playback-js", ":app")
