import java.io.File
import java.net.URI

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.liquidglass.widgets"
    compileSdk = 36

    // Public configuration only; never put API credentials in BuildConfig.
    val privacyPolicyUrl = System.getenv("PRIVACY_POLICY_URL").orEmpty()
    val supportEmail = System.getenv("SUPPORT_EMAIL").orEmpty()
    val validPolicyUrl = runCatching {
        val uri = URI(privacyPolicyUrl)
        uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null &&
            uri.fragment == null && uri.query == null && privacyPolicyUrl.all { it.code in 33..126 && it != '"' && it != '\\' }
    }.getOrDefault(false)
    val validSupportEmail = supportEmail.matches(Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}"))
    fun publicString(value: String) = "\"" + value + "\""

    defaultConfig {
        applicationId = "com.liquidglass.widgets"
        minSdk = 34
        targetSdk = 36
        versionCode = 13
        versionName = "1.4.3-hotfix.2"

        buildConfigField("String", "PRIVACY_POLICY_URL", publicString(if (validPolicyUrl) privacyPolicyUrl else ""))
        buildConfigField("String", "SUPPORT_EMAIL", publicString(if (validSupportEmail) supportEmail else ""))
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
            n.contains("assemblerelease") || n.contains("bundlerelease") || n in setOf("assemblerelease", "bundlerelease", "packagerelease",
                "packagereleasebundle", "signreleasebundle", "validatesigningrelease")
        }
        if (runsReleaseBuild) {
            if (!hasValidReleaseSigning) {
                throw GradleException("Valid production signing credentials are required for release builds.")
            }
            // The same independently pinned certificate guard protects local and CI builds.
            if (!validPolicyUrl || !validSupportEmail) {
                throw GradleException("Production requires a public HTTPS privacy policy URL and a real support email.")
            }
            val javaExecutable = File(System.getProperty("java.home"), "bin/java")
            val guard = rootProject.file("scripts/VerifyReleaseSigner.java")
            val result = ProcessBuilder(javaExecutable.absolutePath, guard.absolutePath, "keystore")
                .inheritIO().start().waitFor()
            if (result != 0) throw GradleException("Production signer verification failed.")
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
