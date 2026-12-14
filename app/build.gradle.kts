import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.kotlin.serialization)
    id("sahl.android.compose")
    id("sahl.hilt")
}

// Local builds read keystore.properties; CI passes the same values as environment variables.
val keystoreProperties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("keystore.properties")).asText.orNull?.let { load(it.reader()) }
}

fun signingValue(name: String, environmentVariable: String): String? =
    keystoreProperties.getProperty(name) ?: providers.environmentVariable(environmentVariable).orNull

android {
    namespace = "io.github.moudjib16.sahl"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.moudjib16.sahl"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "1.4.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        val keystore = signingValue("storeFile", "SAHL_KEYSTORE_FILE")
        // Without a keystore, such as in pull request CI, release builds stay unsigned instead of failing.
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = signingValue("storePassword", "SAHL_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "SAHL_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "SAHL_KEY_PASSWORD")
            }
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            isDefault = true
        }
        create("fdroid") {
            dimension = "distribution"
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":core:datastore"))
    implementation(project(":core:feature-api"))
    implementation(project(":core:notifications"))
    implementation(project(":feature:todo"))
    implementation(project(":feature:budget"))
    implementation(project(":feature:counter"))
    implementation(project(":feature:countdown"))
    implementation(project(":feature:notes"))
    implementation(project(":feature:shopping"))
    implementation(project(":feature:habits"))
    implementation(project(":feature:debts"))
    implementation(project(":feature:timer"))
    implementation(project(":feature:subscriptions"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.reorderable)
    baselineProfile(project(":baselineprofile"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
