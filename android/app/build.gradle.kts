import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

/**
 * Secrets/config resolution order: local.properties -> environment -> placeholder.
 * local.properties is gitignored; CI passes real values via environment variables.
 * The Supabase ANON key is safe to ship in the app (RLS enforces security);
 * never put the service_role key here.
 */
fun configValue(name: String, fallback: String): String {
    val local = rootProject.file("local.properties")
    if (local.exists()) {
        val props = Properties()
        local.inputStream().use { props.load(it) }
        props.getProperty(name)?.takeIf { it.isNotBlank() }?.let { return it }
    }
    return System.getenv(name)?.takeIf { it.isNotBlank() } ?: fallback
}

/** CI passes -PversionCode=<github run number> so every published build is
 *  strictly newer than the previous one (required for in-app auto-update to
 *  be accepted by Android's package installer). */
val ciVersionCode = (project.findProperty("versionCode") as String?)
    ?: (project.findProperty("VERSION_CODE") as String?)
    ?: System.getenv("VERSION_CODE")
val appVersionCode = ciVersionCode?.toIntOrNull() ?: 1

/** Stable signing keystore (CI provides it via GitHub Secrets or the
 *  actions/cache fallback in android-ci.yml). Without a stable signature,
 *  Android refuses to install an update over the existing app. */
val signingKeystorePath = System.getenv("ZALL_KEYSTORE")
    ?: (project.findProperty("ZALL_KEYSTORE") as String?)
val signingKeystorePassword = System.getenv("ZALL_KEYSTORE_PASSWORD")
    ?: (project.findProperty("ZALL_KEYSTORE_PASSWORD") as String?)
val signingKeyAlias = System.getenv("ZALL_KEY_ALIAS")
    ?: (project.findProperty("ZALL_KEY_ALIAS") as String?) ?: "zall"
val hasStableSigning = signingKeystorePath != null && signingKeystorePassword != null

android {
    namespace = "com.zall.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zall.app"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = "1.0.$appVersionCode"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Supabase project "ZAll" (ref bvvtucpzwoifggcbjrmp). The publishable
        // key is safe to ship in the client (RLS enforces authorization);
        // CI/local.properties values override these defaults when present.
        buildConfigField("String", "SUPABASE_URL",
            "\"${configValue("SUPABASE_URL", "https://bvvtucpzwoifggcbjrmp.supabase.co")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY",
            "\"${configValue("SUPABASE_ANON_KEY", "sb_publishable_fUqhoRsUuY8tWhCx1Z22eg_3h5z6SzO")}\"")
        buildConfigField("String", "PUBLIC_BASE_URL",
            "\"${configValue("PUBLIC_BASE_URL", "https://azmifatahi.github.io/ZAll")}\"")
    }

    signingConfigs {
        if (hasStableSigning) {
            create("stable") {
                storeFile = file(signingKeystorePath!!)
                storePassword = signingKeystorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeystorePassword
                storeType = "PKCS12"
            }
        }
    }

    buildTypes {
        debug {
            if (hasStableSigning) signingConfig = signingConfigs.getByName("stable")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasStableSigning) signingConfig = signingConfigs.getByName("stable")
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
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Backend: Supabase REST/Auth/Storage via Ktor + kotlinx.serialization
    implementation("io.ktor:ktor-client-core:3.0.3")
    implementation("io.ktor:ktor-client-android:3.0.3")
    implementation("io.ktor:ktor-client-content-negotiation:3.0.3")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.0.3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // Images (avatar/cover/gallery from Supabase Storage public URLs)
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Background transfer polling (15 min) -> phone-bar notification even
    // when the app is closed (best-effort until FCM is configured).
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // QR code generation (fallback share path, essential for iOS)
    implementation("com.google.zxing:core:3.5.3")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
