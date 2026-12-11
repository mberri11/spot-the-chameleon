import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    // AGP 9 built-in Kotlin: no Kotlin Android plugin here.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.roborazzi)
}

// ---------------------------------------------------------------------------------------------
// local.properties (never committed). Read by key only; values are never logged.
// ---------------------------------------------------------------------------------------------
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

fun localProp(key: String): String? = localProps.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }

// Google's public TEST ids (https://developers.google.com/admob/android/test-ads).
val googleTestAdIds = mapOf(
    "chameleon.admobAppId" to "ca-app-pub-3940256099942544~3347511713",
    "chameleon.bannerId" to "ca-app-pub-3940256099942544/9214589741", // adaptive banner
    "chameleon.interstitialId" to "ca-app-pub-3940256099942544/1033173712",
    "chameleon.rewardedId" to "ca-app-pub-3940256099942544/5224354917",
    "chameleon.appOpenId" to "ca-app-pub-3940256099942544/9257395921",
)

// Gradle property, default true: every ad id is a Google TEST id. When false, ids come from
// local.properties and fall back to the TEST id for any key that is missing.
val useTestAds: Boolean = providers.gradleProperty("chameleon.useTestAds")
    .map { it.trim().toBoolean() }
    .getOrElse(true)

fun adId(key: String): String {
    val testId = googleTestAdIds.getValue(key)
    return if (useTestAds) testId else localProp(key) ?: testId
}

fun String.asBuildConfigString(): String = "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Release signing: only when all four values exist; otherwise release stays unsigned.
val signingKeys = listOf(
    "chameleon.storeFile",
    "chameleon.storePassword",
    "chameleon.keyAlias",
    "chameleon.keyPassword",
)
val hasReleaseSigning = signingKeys.all { localProp(it) != null }

android {
    namespace = "com.simobr.spotthechameleon"
    // API 37, minor 2 (platform android-37.2): Compose BOM 2026.12.00 needs compileSdk >= 37.1.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.simobr.spotthechameleon"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        manifestPlaceholders["admobAppId"] = adId("chameleon.admobAppId")
        buildConfigField("boolean", "USE_TEST_ADS", useTestAds.toString())
        buildConfigField("String", "BANNER_AD_UNIT_ID", adId("chameleon.bannerId").asBuildConfigString())
        buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", adId("chameleon.interstitialId").asBuildConfigString())
        buildConfigField("String", "REWARDED_AD_UNIT_ID", adId("chameleon.rewardedId").asBuildConfigString())
        buildConfigField("String", "APP_OPEN_AD_UNIT_ID", adId("chameleon.appOpenId").asBuildConfigString())
        // Comma-separated AdMob test device hashes; empty by default.
        buildConfigField(
            "String",
            "TEST_DEVICE_IDS",
            (localProp("chameleon.testDeviceIds") ?: "").asBuildConfigString(),
        )
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(localProp("chameleon.storeFile")!!)
                storePassword = localProp("chameleon.storePassword")
                keyAlias = localProp("chameleon.keyAlias")
                keyPassword = localProp("chameleon.keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                // Robolectric SDK 36 needs JDK 21. Resolved by Gradle toolchains: no machine path.
                test.javaLauncher.set(
                    javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) },
                )
            }
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    sourceSets {
        getByName("test") {
            // GoldenTest reads tools/ref/chameleon_golden.json in place (no copy): regenerating the
            // golden after difficulty tuning is picked up with no second step. Domain tests read
            // repo-root content/ the same way.
            resources.srcDir(rootProject.file("tools/ref"))
            resources.srcDir(rootProject.file("content"))
        }
        getByName("debug") {
            // Room schema JSON for MigrationTestHelper: Robolectric reads the debug variant's merged
            // assets (unit-test assets are not merged). Debug APK only, never release.
            assets.srcDir(layout.projectDirectory.dir("schemas"))
        }
    }
}

// Room: every schema version is exported to app/schemas/ and committed. From v1 on, every
// schema change needs a Migration and a MigrationTestHelper test.
ksp {
    arg("room.schemaLocation", layout.projectDirectory.dir("schemas").asFile.path)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// ---------------------------------------------------------------------------------------------
// content/ (repo root, source of truth) -> app/src/main/assets/content/ before assets merge.
// ---------------------------------------------------------------------------------------------
val copyContent = tasks.register<Sync>("copyContent") {
    description = "Copies repo-root content/ into app/src/main/assets/content/."
    from(rootProject.layout.projectDirectory.dir("content"))
    into(layout.projectDirectory.dir("src/main/assets/content"))
}

tasks.named("preBuild") { dependsOn(copyContent) }
tasks.configureEach {
    if (name.startsWith("merge") && name.endsWith("Assets")) dependsOn(copyContent)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.androidx.browser)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    kspTest(libs.kotlin.metadata.jvm)
    testImplementation(libs.androidx.room.testing)
}
