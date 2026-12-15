plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val buildNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "com.novasec.firstfruits"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.novasec.firstfruits"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"
        buildConfigField("boolean", "TEST_HOOKS", "false")
    }

    signingConfigs {
        create("firstfruits") {
            // A private key from the repo's secrets when one is set (see README),
            // otherwise the starter key in keystore/, which is public now that the repo is.
            val privateKey = System.getenv("FF_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
            if (privateKey != null) {
                storeFile = file(privateKey)
                storePassword = System.getenv("FF_STORE_PASSWORD")
                keyAlias = System.getenv("FF_KEY_ALIAS")
                keyPassword = System.getenv("FF_KEY_PASSWORD")
            } else {
                storeFile = rootProject.file("keystore/firstfruits.jks")
                storePassword = "firstfruits"
                keyAlias = "firstfruits"
                keyPassword = "firstfruits"
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("firstfruits")
        }
        getByName("debug") {
            signingConfig = signingConfigs.getByName("firstfruits")
        }
        // Same app id and key as release, plus hooks the emulator check uses.
        create("ci") {
            initWith(getByName("release"))
            buildConfigField("boolean", "TEST_HOOKS", "true")
            matchingFallbacks += listOf("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    androidResources {
        noCompress += listOf()
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
}
