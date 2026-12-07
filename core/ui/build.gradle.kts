plugins {
    id("sahl.android.library")
    id("sahl.android.compose")
}

android {
    namespace = "io.github.moudjib16.sahl.core.ui"
}

dependencies {
    implementation(project(":core:common"))
}
