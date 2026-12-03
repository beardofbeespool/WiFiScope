// Root build file. We only *declare* plugin versions here ("apply false");
// the :app module actually applies them. Versions come from gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
