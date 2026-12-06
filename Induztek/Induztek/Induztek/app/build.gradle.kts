import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)

    //id("com.android.application")
    id("com.google.gms.google-services")
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

val apiUrl = providers.gradleProperty("API_URL")
    .orElse(localProperties.getProperty("API_URL", "http://192.168.1.97:8080/"))
    .get()
    .removeSuffix("/") + "/"

val releaseStorePassword = providers.gradleProperty("INDUZTEK_STORE_PASSWORD")
    .orElse(localProperties.getProperty("INDUZTEK_STORE_PASSWORD", ""))
    .get()

val releaseKeyPassword = providers.gradleProperty("INDUZTEK_KEY_PASSWORD")
    .orElse(localProperties.getProperty("INDUZTEK_KEY_PASSWORD", ""))
    .get()

android {
    namespace = "cl.duoc.induztek"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.induztek"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"




        buildConfigField("String", "API_URL", "\"$apiUrl\"")
    }



    signingConfigs {
        create("release") {
            storeFile = file("induztek-release.jks")
            storePassword = releaseStorePassword
            keyAlias = "induztek"
            keyPassword = releaseKeyPassword
        }
    }





    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.6.1")
    implementation("androidx.navigation:navigation-compose:2.10.2")

    implementation("at.favre.lib:bcrypt:0.10.2")

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    //holi
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")


    //implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    //implementation("com.google.firebase:firebase-analytics")
}