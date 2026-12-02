import java.util.Properties
import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use(::load)
}

fun quoted(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

fun localString(name: String, fallback: String = ""): String =
    quoted(providers.gradleProperty(name).orElse(localProperties.getProperty(name, fallback)).get())

val firebaseConfig = file("google-services.json").takeIf { it.isFile }?.let {
    JsonSlurper().parse(it) as Map<*, *>
}
val firebaseProject = firebaseConfig?.get("project_info") as? Map<*, *>
val firebaseClient = (firebaseConfig?.get("client") as? List<*>).orEmpty()
    .filterIsInstance<Map<*, *>>()
    .firstOrNull {
        val client = it["client_info"] as? Map<*, *>
        val android = client?.get("android_client_info") as? Map<*, *>
        android?.get("package_name") == "com.example.lr_1"
    }
val firebaseAppId = (firebaseClient?.get("client_info") as? Map<*, *>)?.get("mobilesdk_app_id")
val firebaseApiKey = ((firebaseClient?.get("api_key") as? List<*>)?.firstOrNull() as? Map<*, *>)
    ?.get("current_key")

android {
    namespace = "com.example.lr_1"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.lr_1"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField(
            "String",
            "CLOUD_BASE_URL",
            localString("CLOUD_BASE_URL", "https://jsonplaceholder.typicode.com/"),
        )
        buildConfigField(
            "String",
            "CLOUD_UPLOAD_PATH",
            localString("CLOUD_UPLOAD_PATH", "posts"),
        )
        buildConfigField(
            "String",
            "CLOUD_COMMAND_PATH",
            localString("CLOUD_COMMAND_PATH", "todos/19"),
        )
        buildConfigField("String", "FIREBASE_PROJECT_ID", localString("FIREBASE_PROJECT_ID", firebaseProject?.get("project_id")?.toString().orEmpty()))
        buildConfigField("String", "FIREBASE_DATABASE_URL", localString("FIREBASE_DATABASE_URL", firebaseProject?.get("firebase_url")?.toString().orEmpty()))
        buildConfigField("String", "FIREBASE_APPLICATION_ID", localString("FIREBASE_APPLICATION_ID", firebaseAppId?.toString().orEmpty()))
        buildConfigField("String", "FIREBASE_API_KEY", localString("FIREBASE_API_KEY", firebaseApiKey?.toString().orEmpty()))
        buildConfigField("String", "FIREBASE_EMULATOR_HOST", quoted(""))
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
            buildConfigField("String", "FIREBASE_EMULATOR_HOST", localString("FIREBASE_EMULATOR_HOST"))
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        noCompress += "tflite"
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.litert)
    implementation(libs.vico.compose)
    implementation(libs.vico.compose.m3)
    implementation(libs.koin.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.coroutines.play.services)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
