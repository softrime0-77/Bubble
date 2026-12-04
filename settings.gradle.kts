pluginManagement {
    repositories {
        google()
        // Maven Central의 구글 미러 (CI 러너가 Maven Central에서 429를 받을 때 대비, 같은 파일)
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Maven Central의 구글 미러 (CI 러너가 Maven Central에서 429를 받을 때 대비, 같은 파일)
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        // 원스토어 인앱 결제 SDK (원스토어 빌드에서만 씀). 원스토어 라이브러리만 여기서 받음
        maven("https://repo.onestore.net/repository/onestore-sdk-public") {
            content { includeGroup("com.onestorecorp.sdk") }
        }
    }
}
rootProject.name = "Bubble"
include(":app")
