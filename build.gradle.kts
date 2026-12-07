// Fichero de build raíz: solo declara los plugins, cada módulo los aplica.
// Con AGP 9 Kotlin viene integrado, así que no hace falta el plugin kotlin-android.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.google.services) apply false
}
