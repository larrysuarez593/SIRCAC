import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}
val supabaseUrl = localProps.getProperty("SUPABASE_URL", "").trim()
val supabasePublishableKey = localProps.getProperty("SUPABASE_PUBLISHABLE_KEY", "").trim()

if (supabaseUrl.isNotEmpty() && !supabaseUrl.startsWith("https://")) {
    throw GradleException("SUPABASE_URL debe usar HTTPS (se recibió una URL no segura).")
}
if (supabasePublishableKey.startsWith("sb_secret_")
    || supabasePublishableKey.contains("service_role", ignoreCase = true)
    || supabasePublishableKey.startsWith("sbp_")
) {
    throw GradleException("PROHIBIDO incluir claves secretas o service_role en el APK. Usa únicamente SUPABASE_PUBLISHABLE_KEY (sb_publishable_...).")
}

fun escaparBuildConfigString(valor: String): String =
    valor.replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.larrysuarez.sirca"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.larrysuarez.sirca"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "SUPABASE_URL", "\"${escaparBuildConfigString(supabaseUrl)}\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"${escaparBuildConfigString(supabasePublishableKey)}\"")

        javaCompileOptions {
            annotationProcessorOptions {
                arguments += mapOf("room.schemaLocation" to "$projectDir/schemas")
            }
        }
    }

    buildFeatures {
        buildConfig = true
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
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room3.runtime)
    implementation(libs.androidx.sqlite)
    implementation(libs.sqlcipher.android)
    annotationProcessor(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
