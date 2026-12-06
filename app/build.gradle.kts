import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Firebase 설정 파일(app/google-services.json)이 있을 때만 온라인 기능을 켭니다.
// 없으면 앱은 AI 연습 모드만으로 동작합니다.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// 고정 서명 키 (구글 로그인은 Firebase에 등록한 SHA-1과 서명이 같아야 동작함)
// keystore/bubble.jks 는 저장소에 올리지 않고, 비밀번호는 local.properties 또는 환경변수로 받습니다.
val bubbleKeystore = rootProject.file("keystore/bubble.jks")
val bubbleKeystorePassword: String? = System.getenv("BUBBLE_KEYSTORE_PASSWORD")
    ?: rootProject.file("local.properties").takeIf { it.exists() }?.let { f ->
        Properties().apply { f.inputStream().use { load(it) } }.getProperty("bubbleKeystorePassword")
    }

// 원스토어 라이선스 키(공개키, 비밀 아님): 원스토어 개발자센터 > 앱 > 수익화 > 라이선스 관리.
// 원스토어 SDK가 결제 데이터 서명을 확인할 때 씀. 실제 지급 전 확인은 서버(verifyOneStorePurchase)가 함
val onestorePublicKey =
    "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDKqaS052YrIrqVvyyX7jucVY4uK1P9kPXMjkhnrJwHqRFT8i7lAwrTTQzsoeR0KvlNz4r1n1BVJjOywi8q65KTNzGW1Ehe3cg4vNj7v5fgqkmMgS5efKkjm2McBRojKX3yks7s3dynozs84l18nOQ4TQay1GFXKW6OPRpThBDmqwIDAQAB"

android {
    namespace = "com.bubble.game"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.softrime.bubble"
        minSdk = 24
        targetSdk = 36
        versionCode = 62
        versionName = "1.43.0"

        // 원스토어용 빌드(onestore)에서만 true: 구글 플레이 결제 대신 원스토어 결제를 씀
        buildConfigField("Boolean", "ONESTORE", "false")
        buildConfigField("String", "ONESTORE_PUBLIC_KEY", "\"\"")

        // AdMob 앱 ID (AndroidManifest의 meta-data로 들어감)
        manifestPlaceholders["admobAppId"] = "ca-app-pub-4615819907336992~2572585109"
    }

    signingConfigs {
        if (bubbleKeystore.exists() && bubbleKeystorePassword != null) {
            create("bubble") {
                storeFile = bubbleKeystore
                storePassword = bubbleKeystorePassword
                keyAlias = "bubble"
                keyPassword = bubbleKeystorePassword
            }
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("bubble")?.let { signingConfig = it }
            // 개발 중에는 반드시 구글 테스트 광고 (실제 광고를 직접 보면 계정 정지 위험)
            buildConfigField("String", "REWARDED_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/5354046379\"")
            buildConfigField("String", "INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
        }
        release {
            signingConfigs.findByName("bubble")?.let { signingConfig = it }
            buildConfigField("String", "REWARDED_INTERSTITIAL_ID", "\"ca-app-pub-4615819907336992/6715010091\"")
            buildConfigField("String", "INTERSTITIAL_ID", "\"ca-app-pub-4615819907336992/2794066059\"")
            // R8로 코드 축소·난독화, 안 쓰는 리소스 제거
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // 원스토어 출시용: release와 같고, 결제만 원스토어 인앱 결제로 바꿈 (./gradlew assembleOnestore)
        // src/onestore: 원스토어 결제 코드 + AndroidManifest(구글 BILLING 권한 제거, 원스토어 queries 추가)
        create("onestore") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            buildConfigField("Boolean", "ONESTORE", "true")
            buildConfigField("String", "ONESTORE_PUBLIC_KEY", "\"$onestorePublicKey\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-functions")
    // 📊 설치·결제·대전 측정 (Google Ads 앱 캠페인용)
    implementation("com.google.firebase:firebase-analytics")
    // 🔔 푸시 알림 (주간 랭킹 마감 전)
    implementation("com.google.firebase:firebase-messaging")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    // 예전 구글 로그인 창 (Credential Manager가 [16] 등으로 실패할 때 대체 + 오류 코드 확인)
    implementation("com.google.android.gms:play-services-auth:21.1.1")
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    implementation("com.google.android.ump:user-messaging-platform:3.1.0")
    implementation("com.android.billingclient:billing-ktx:8.0.0")
    // 원스토어 인앱 결제 SDK v21 (원스토어 빌드에만 들어감)
    "onestoreImplementation"("com.onestorecorp.sdk:sdk-iap:21.04.00")
    implementation("com.android.installreferrer:installreferrer:2.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Robolectric이 테스트 도중에 안드로이드 라이브러리(android-all, 약 150MB)를 Maven에서 직접 받다가
// 다운로드가 끊기면 테스트가 무더기로 실패함 (CI #119). Gradle이 미리 받아(캐시됨) 폴더에 두고,
// Robolectric은 오프라인으로 그 폴더만 보게 함. robolectric 버전을 올리면 아래 버전도 같이 바꿀 것.
// 같은 라이브러리의 두 버전이라 한 묶음에 넣으면 Gradle이 새 버전 하나만 남김 → 버전마다 따로
val robolectricJars34: Configuration by configurations.creating
val robolectricJars35: Configuration by configurations.creating
dependencies {
    robolectricJars34("org.robolectric:android-all-instrumented:14-robolectric-10818077-i7")
    robolectricJars35("org.robolectric:android-all-instrumented:15-robolectric-12650502-i7")
}
val robolectricDir = layout.buildDirectory.dir("robolectric-jars")
val copyRobolectricJars by tasks.registering(Copy::class) {
    from(robolectricJars34, robolectricJars35)
    into(robolectricDir)
}
tasks.withType<Test>().configureEach {
    dependsOn(copyRobolectricJars)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", robolectricDir.get().asFile.absolutePath)
}
