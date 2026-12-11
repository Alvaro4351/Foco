import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.Properties
import javax.inject.Inject
import org.gradle.process.ExecOperations

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

// Dirección de n8n. Se cambia en local.properties (n8n.baseUrl=...) sin tocar el código.
// Por defecto, localhost: la tarea adbReverseN8n (al final del archivo) hace que el localhost
// del emulador sea el del PC, donde corre n8n en Docker.
// Se lee con providers para que la caché de configuración de Gradle note los cambios.
val n8nBaseUrl: String = providers
    .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
    .asText
    .map { text -> Properties().apply { load(text.reader()) }.getProperty("n8n.baseUrl").orEmpty() }
    .orNull
    ?.takeIf { it.isNotBlank() }
    ?: "http://localhost:5678"

android {
    namespace = "com.pamn.foco"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.pamn.foco"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "N8N_BASE_URL", "\"$n8nBaseUrl\"")
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true // BuildConfig.DEBUG (Timber) y N8N_BASE_URL
    }
}

// Room exporta el esquema de la base de datos a app/schemas/
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // AndroidX y Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    // Room (base de datos local)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // WorkManager (sincronización y recordatorios)
    implementation(libs.androidx.work.runtime.ktx)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)

    // Corrutinas
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // Logging
    implementation(libs.timber)

    // Tests
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// ---------- adb reverse automático para hablar con n8n desde el emulador ----------
// Al compilar la versión debug (al pulsar Run), ejecuta "adb reverse tcp:5678 tcp:5678":
// así el localhost del emulador (o de un móvil conectado por USB) apunta al PC.
// Si no hay ningún dispositivo, o hay varios, no rompe el build: solo avisa.
abstract class AdbReverseTask : DefaultTask() {
    @get:Inject abstract val execOperations: ExecOperations
    @get:Internal abstract val adb: RegularFileProperty
    @get:Input abstract val port: Property<Int>

    init {
        outputs.upToDateWhen { false } // tiene que ejecutarse siempre
    }

    @TaskAction
    fun reverse() {
        val adbFile = adb.get().asFile
        val p = port.get()
        if (!adbFile.exists()) {
            logger.lifecycle("adb no encontrado: haz a mano \"adb reverse tcp:$p tcp:$p\" para llegar a n8n.")
            return
        }
        val result = execOperations.exec {
            commandLine(adbFile.absolutePath, "reverse", "tcp:$p", "tcp:$p")
            isIgnoreExitValue = true
            standardOutput = ByteArrayOutputStream()
            errorOutput = ByteArrayOutputStream()
        }
        if (result.exitValue == 0) {
            logger.lifecycle("adb reverse tcp:$p listo: la app llega a n8n en localhost:$p")
        } else {
            logger.lifecycle("adb reverse no se ha podido hacer (¿emulador cerrado o varios dispositivos?). Las automatizaciones no llegarán a n8n hasta que se haga.")
        }
    }
}

val n8nUri = URI(n8nBaseUrl)
if (n8nUri.host == "localhost" || n8nUri.host == "127.0.0.1") {
    val adbReverseN8n = tasks.register<AdbReverseTask>("adbReverseN8n") {
        group = "foco"
        description = "Conecta el localhost del emulador con n8n en este PC (adb reverse)"
        adb.set(androidComponents.sdkComponents.adb)
        port.set(if (n8nUri.port > 0) n8nUri.port else 80)
    }
    tasks.matching { it.name == "preDebugBuild" || it.name == "assembleDebug" }.configureEach { dependsOn(adbReverseN8n) }
}