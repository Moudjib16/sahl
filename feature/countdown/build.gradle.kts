plugins {
    id("sahl.feature")
    id("sahl.room")
}

android {
    namespace = "io.github.moudjib16.sahl.feature.countdown"
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
