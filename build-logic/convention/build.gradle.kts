plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.room.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidLibrary") {
            id = "sahl.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "sahl.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
        register("hilt") {
            id = "sahl.hilt"
            implementationClass = "HiltConventionPlugin"
        }
        register("room") {
            id = "sahl.room"
            implementationClass = "RoomConventionPlugin"
        }
        register("feature") {
            id = "sahl.feature"
            implementationClass = "FeatureConventionPlugin"
        }
    }
}
