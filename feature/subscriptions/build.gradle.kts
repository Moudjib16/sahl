plugins {
    id("sahl.feature")
    id("sahl.room")
}

android {
    namespace = "io.github.moudjib16.sahl.feature.subscriptions"
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(project(":core:datastore"))
    implementation(project(":core:notifications"))
    implementation(libs.androidx.work.runtime)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
