plugins {
    alias(libs.plugins.android.application)
}

val agentName = providers.gradleProperty("agentName").getOrElse("Agent")
android {
    namespace = "com.blendedxr.gls.agent"
    compileSdk {
        version = release(37)
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    defaultConfig {
        applicationId = "com.blendedxr.gls.agent"
        minSdk = 34
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "AGENT_NAME", "\"$agentName\"")
        resValue("string", "app_name", agentName)
        resValue("string", "accessibility_description", "Lets $agentName switch apps.")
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
}

dependencies {
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation(libs.signalr)
    implementation(libs.kotlinx.coroutines.rx3)
}