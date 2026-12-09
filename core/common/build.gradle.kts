plugins {
    id("sahl.android.library")
}

android {
    namespace = "io.github.moudjib16.sahl.core.common"
}

dependencies {
    api(libs.kotlinx.coroutines.android)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
