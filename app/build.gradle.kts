import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release secrets come from a Gradle property, an environment variable or the git-ignored
// local.properties / keystore.properties files. Nothing secret is committed.
val localProps = Properties().apply {
    listOf("local.properties", "keystore.properties").forEach { name ->
        val f = rootProject.file(name)
        if (f.isFile) f.inputStream().use { load(it) }
    }
}
fun secret(name: String, default: String = ""): String =
    listOf(project.findProperty(name) as? String, System.getenv(name), localProps.getProperty(name))
        .map { it?.trim()?.removeSurrounding("\"") }
        .firstOrNull { !it.isNullOrBlank() } ?: default

// Google's public test IDs. Debug builds always use them so you never click your own live ads.
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerId = "ca-app-pub-3940256099942544/9214589741"
fun quoted(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "").replace("\r", "") + "\""

android {
    namespace = "com.sushanth.hopshare"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.sushanth.hopshare"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["MAPS_API_KEY"] = secret("MAPS_API_KEY")
        // Google Places API (New) key for place search (Google Maps coverage). Empty -> free Photon/OSM search.
        buildConfigField("String", "PLACES_API_KEY", quoted(secret("PLACES_API_KEY", secret("MAPS_API_KEY"))))
        manifestPlaceholders["ADMOB_APP_ID"] = testAdmobAppId
        buildConfigField("String", "ADMOB_BANNER_ID", quoted(testBannerId))
        buildConfigField("boolean", "USING_TEST_ADS", "true")
        // Play product id of the one-time "HopShare Pro" (remove ads) purchase. Create it in Play Console.
        buildConfigField("String", "PRO_PRODUCT_ID", quoted(secret("PRO_PRODUCT_ID", "hopshare_pro")))
        buildConfigField("String", "PRIVACY_POLICY_URL", quoted(secret("PRIVACY_POLICY_URL", "https://sushanth.github.io/hopshare/privacy-policy.html")))
        buildConfigField("String", "SUPPORT_EMAIL", quoted(secret("SUPPORT_EMAIL", "sushanthhegde489@gmail.com")))
        // Optional Uber affiliate client id (Uber "Ride Request" deep links credit referrals to it).
        buildConfigField("String", "UBER_CLIENT_ID", quoted(secret("UBER_CLIENT_ID")))
    }

    signingConfigs {
        create("release") {
            val storePath = secret("RELEASE_STORE_FILE")
            if (storePath.isNotBlank()) {
                storeFile = rootProject.file(storePath)
                storePassword = secret("RELEASE_STORE_PASSWORD")
                keyAlias = secret("RELEASE_KEY_ALIAS")
                keyPassword = secret("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // Live AdMob ids when provided; otherwise the build keeps Google's test ids (safe, earns nothing).
            val liveAppId = secret("ADMOB_APP_ID")
            val liveBannerId = secret("ADMOB_BANNER_ID")
            val hasLiveAds = liveAppId.isNotBlank() && liveBannerId.isNotBlank()
            if (hasLiveAds) {
                manifestPlaceholders["ADMOB_APP_ID"] = liveAppId
                buildConfigField("String", "ADMOB_BANNER_ID", quoted(liveBannerId))
                buildConfigField("boolean", "USING_TEST_ADS", "false")
            }
            if (secret("RELEASE_STORE_FILE").isNotBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        // androidx's ExperimentalDetector crashes while analysing HopShareApp.kt ("bug in lint"), which blocks
        // lintVital and therefore every release build. Kotlin's compiler still enforces @RequiresOptIn.
        disable += setOf("UnsafeOptInUsageError", "UnsafeOptInUsageWarning")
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
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.services.location)
    implementation(libs.play.services.maps)
    implementation(libs.maps.compose)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.billing)
    implementation(libs.osmdroid.android)
    implementation(libs.maplibre.android)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}