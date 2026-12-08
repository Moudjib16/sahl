plugins {
    id("sahl.feature")
    id("sahl.room")
}

android {
    namespace = "io.github.moudjib16.sahl.feature.budget"
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(project(":core:datastore"))
    implementation(libs.vico.compose.m3)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
