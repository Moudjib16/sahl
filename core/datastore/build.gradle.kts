plugins {
    id("sahl.android.library")
    id("sahl.hilt")
}

android {
    namespace = "io.github.moudjib16.sahl.core.datastore"
}

dependencies {
    api(project(":core:common"))
    api(libs.androidx.datastore.preferences)
    testImplementation(libs.kotlinx.coroutines.test)
}
