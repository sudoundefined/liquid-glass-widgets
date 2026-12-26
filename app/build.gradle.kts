plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.liquidglass.widgets"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.liquidglass.widgets"
        minSdk = 34
        targetSdk = 36
        versionCode = 7
        versionName = "1.3.3"

        testInstrumentationRunner = "com.liquidglass.widgets.qa.WidgetHostSmokeInstrumentation"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    val releaseStorePath = System.getenv("RELEASE_STORE_FILE")
    val releaseStorePassword = System.getenv("RELEASE_STORE_PASSWORD")
    val releaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS")
    val releaseKeyPassword = System.getenv("RELEASE_KEY_PASSWORD")
    val hasValidReleaseSigning = !releaseStorePath.isNullOrBlank() &&
        file(releaseStorePath).isFile &&
        !releaseStorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

    // Optional stable QA keystore (keeps debug/QA upgrades signature-compatible when configured)
    val qaStorePath = System.getenv("QA_STORE_FILE")
    val qaStorePassword = System.getenv("QA_STORE_PASSWORD")
    val qaKeyAlias = System.getenv("QA_KEY_ALIAS")
    val qaKeyPassword = System.getenv("QA_KEY_PASSWORD")
    val hasValidQaSigning = !qaStorePath.isNullOrBlank() &&
        file(qaStorePath).isFile &&
        !qaStorePassword.isNullOrBlank() &&
        !qaKeyAlias.isNullOrBlank() &&
        !qaKeyPassword.isNullOrBlank()

    signingConfigs {
        if (hasValidReleaseSigning) {
            create("release") {
                storeFile = file(releaseStorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
        if (hasValidQaSigning) {
            create("qa") {
                storeFile = file(qaStorePath!!)
                storePassword = qaStorePassword
                keyAlias = qaKeyAlias
                keyPassword = qaKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("boolean", "SHOW_DEV_TOOLS", "false")
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ""
            isDebuggable = true
            buildConfigField("boolean", "SHOW_DEV_TOOLS", "true")
            if (hasValidQaSigning) {
                signingConfig = signingConfigs.findByName("qa")
            }
        }
    }

    gradle.taskGraph.whenReady {
        val runsReleaseBuild = allTasks.any { task ->
            val n = task.name.lowercase()
            n.contains("assemblerelease") || n.contains("bundlerelease")
        }
        if (runsReleaseBuild && !hasValidReleaseSigning) {
            throw GradleException(
                "Release signing credentials are missing or RELEASE_STORE_FILE does not exist. " +
                    "Set RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD, RELEASE_KEY_ALIAS, and RELEASE_KEY_PASSWORD."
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("io.coil-kt:coil-compose:2.7.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
