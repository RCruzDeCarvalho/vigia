plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val appVersion = "0.4"
val appVersionCode = 4

android {
    namespace = "pt.ricardo.vigia"
    compileSdk = 35

    defaultConfig {
        applicationId = "pt.ricardo.vigia"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersion
        // De onde a app lê o histórico. A tarefa agendada da Alice actualiza este ficheiro.
        buildConfigField(
            "String", "DADOS_URL",
            "\"https://raw.githubusercontent.com/RCruzDeCarvalho/vigia/main/dados.json\""
        )
        buildConfigField(
            "String", "PAGINA_URL",
            "\"https://claude.ai/artifact/MTeu6hwxfpXVveULYxifZp\""
        )
    }

    signingConfigs {
        // Chave fixa no repositório, para que as compilações daqui e do GitHub
        // se instalem por cima umas das outras sem desinstalar.
        getByName("debug") {
            storeFile = rootProject.file("keystore/vigia.keystore")
            storePassword = "vigia-app"
            keyAlias = "vigia"
            keyPassword = "vigia-app"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    applicationVariants.all {
        outputs.all {
            (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName =
                if (buildType.name == "release") "Vigia-$appVersion.apk" else "Vigia-$appVersion-debug.apk"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
