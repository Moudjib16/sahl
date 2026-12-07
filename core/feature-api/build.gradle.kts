plugins {
    id("sahl.android.library")
    id("sahl.android.compose")
}

android {
    namespace = "io.github.moudjib16.sahl.core.featureapi"
}

dependencies {
    api(libs.androidx.navigation.compose)
    api(libs.kotlinx.serialization.json)
}
