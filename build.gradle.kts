import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
//    id("com.google.devtools.ksp")
}

android {
    namespace = "com.bangtx1.navigationr"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.bangtx1.navigationr"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        val props = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.exists()) f.inputStream().use { load(it) }
        }
        val apiKey = props.getProperty("MAP_API_KEY") ?: ""
        buildConfigField("String", "API_KEY", "\"$apiKey\"")
        val googleApiKey = props.getProperty("GOOGLE_MAP_API_KEY") ?: ""
        buildConfigField("String", "GOOGLE_API_KEY", "\"$googleApiKey\"")
    }

    buildFeatures{
        buildConfig = true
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
//    kotlinOptions {
//        jvmTarget = "17"
//    }
}
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)

    implementation("com.google.android.gms:play-services-location:21.3.0")

    implementation("androidx.car.app:app:1.7.0")
    implementation("androidx.car.app:app-automotive:1.7.0")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Optional HTTP client if you later wire Google Places/Directions REST
    implementation("com.squareup.okhttp3:okhttp:5.3.2")

//    implementation("androidx.room:room-runtime:2.3.4")
//    implementation("androidx.room:room-ktx:2.3.4")
//    ksp("androidx.room:room-compiler:2.3.4")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}