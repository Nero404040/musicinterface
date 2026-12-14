plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

// Firma de la versión publicada. La clave y sus contraseñas NUNCA están en el repo:
// - en el PC salen de ~/.gradle/gradle.properties (mi.keystore.path, mi.keystore.password, mi.key.alias, mi.key.password);
// - en GitHub Actions, de los secretos del repo como variables de entorno (MI_KEYSTORE_PATH, …).
// Sin ellas, la release se compila sin firmar.
fun secret(env: String, prop: String): String? =
  providers.environmentVariable(env).orElse(providers.gradleProperty(prop)).orNull?.takeIf { it.isNotBlank() }

val releaseKeystore = secret("MI_KEYSTORE_PATH", "mi.keystore.path")

android {
  namespace = "com.nero.musicinterface"
  compileSdk = 36
  defaultConfig {
    applicationId = "com.nero.musicinterface"
    minSdk = 31
    targetSdk = 36
    // En GitHub Actions se ponen desde la etiqueta (v1.2.0) y el nº de ejecución.
    versionCode = providers.environmentVariable("MI_VERSION_CODE").orNull?.toIntOrNull() ?: 1
    versionName = providers.environmentVariable("MI_VERSION_NAME").orNull ?: "1.0"
  }

  signingConfigs {
    if (releaseKeystore != null) {
      create("release") {
        storeFile = file(releaseKeystore)
        storePassword = secret("MI_KEYSTORE_PASSWORD", "mi.keystore.password")
        keyAlias = secret("MI_KEY_ALIAS", "mi.key.alias")
        keyPassword = secret("MI_KEY_PASSWORD", "mi.key.password")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      signingConfig = signingConfigs.findByName("release")
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)


}
