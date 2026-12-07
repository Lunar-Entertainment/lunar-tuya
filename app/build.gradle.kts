import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.androidx.room)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

fun propOrEmpty(key: String): String =
    (localProperties.getProperty(key) ?: project.findProperty(key) as? String ?: "")
        .replace("\"", "")
        .trim()

val tuyaAppKey = propOrEmpty("THING_SMART_APPKEY")
val tuyaAppSecret = propOrEmpty("THING_SMART_SECRET")
val googleWebClientId = propOrEmpty("GOOGLE_HOME_WEB_CLIENT_ID")
val googleCloudProjectId = propOrEmpty("GOOGLE_HOME_CLOUD_PROJECT_ID")
val lunarBridgeUrl = propOrEmpty("LUNAR_BRIDGE_URL")
val lunarBridgeToken = propOrEmpty("LUNAR_BRIDGE_TOKEN")

fun detectGoogleHome17Version(): String? {
    val explicit = propOrEmpty("GOOGLE_HOME_SDK_VERSION")
    val candidates = listOf(
        rootProject.file("mavenLocal/com/google/android/gms/play-services-home"),
        file("${System.getProperty("user.home")}/.m2/repository/com/google/android/gms/play-services-home")
    )
    if (explicit.startsWith("17.")) {
        val foundExplicit = candidates.any { dir ->
            File(dir, "$explicit/play-services-home-$explicit.aar").exists() ||
                File(dir, "$explicit/play-services-home-$explicit.pom").exists()
        }
        if (foundExplicit) return explicit
    }
    return candidates
        .filter { it.isDirectory }
        .flatMap { dir -> dir.listFiles()?.toList().orEmpty() }
        .filter { it.isDirectory && it.name.startsWith("17.") }
        .map { it.name }
        .sorted()
        .lastOrNull()
}

val googleHome17Version = detectGoogleHome17Version()
val hasGoogleHomeSdk17 = googleHome17Version != null

android {
    namespace = "com.lunarentertainment.lunartuya"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lunarentertainment.lunartuya"
        minSdk = if (hasGoogleHomeSdk17) 29 else 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["THING_SMART_APPKEY"] = tuyaAppKey
        manifestPlaceholders["THING_SMART_SECRET"] = tuyaAppSecret
        manifestPlaceholders["GOOGLE_HOME_CLOUD_PROJECT_ID"] = googleCloudProjectId
        manifestPlaceholders["GOOGLE_HOME_WEB_CLIENT_ID"] = googleWebClientId

        buildConfigField(
            "boolean",
            "HAS_TUYA_CREDENTIALS",
            "${tuyaAppKey.isNotBlank() && tuyaAppSecret.isNotBlank()}"
        )
        buildConfigField("boolean", "HAS_GOOGLE_HOME_SDK_17", "$hasGoogleHomeSdk17")
        buildConfigField("String", "GOOGLE_HOME_WEB_CLIENT_ID", "\"$googleWebClientId\"")
        buildConfigField("String", "GOOGLE_HOME_CLOUD_PROJECT_ID", "\"$googleCloudProjectId\"")
        buildConfigField("String", "LUNAR_BRIDGE_URL", "\"$lunarBridgeUrl\"")
        buildConfigField("String", "LUNAR_BRIDGE_TOKEN", "\"$lunarBridgeToken\"")

        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    sourceSets {
        getByName("main") {
            java.srcDir(if (hasGoogleHomeSdk17) "src/googleHomeSdk/java" else "src/googleHomeFallback/java")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            pickFirsts += setOf(
                "lib/*/libc++_shared.so",
                "lib/*/libgnustl_shared.so",
                "lib/*/liblog.so",
                "lib/*/libopenh264.so",
                "lib/*/libyuv.so"
            )
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

configurations.all {
    exclude(group = "com.thingclips.smart", module = "thingsmart-modularCampAnno")
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.media)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // Google Home APIs SDK (17.x local Maven when installed, otherwise public 16.0.0 fallback)
    if (googleHome17Version != null) {
        implementation("com.google.android.gms:play-services-home:$googleHome17Version")
        implementation("com.google.android.gms:play-services-home-types:$googleHome17Version")
    } else {
        implementation(libs.play.services.home.fallback)
    }
    implementation(libs.play.services.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.okhttp)

    implementation(libs.thingsmart)
    implementation(libs.fastjson)
    implementation(libs.okhttp.urlconnection)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
