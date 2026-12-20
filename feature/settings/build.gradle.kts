plugins {
    alias(libs.plugins.tichu.android.feature)
}

android {
    namespace = "ch.tichu.counter.feature.settings"
    buildFeatures {
        buildConfig = true
    }
}
