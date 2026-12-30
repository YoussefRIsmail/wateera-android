import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.wateera.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.wateera.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 24
        versionName = "4.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        val webClientId = (System.getenv("WATEERA_GOOGLE_WEB_CLIENT_ID")
            ?: (project.findProperty("WATEERA_GOOGLE_WEB_CLIENT_ID") as? String)
            ?: "").trim()
        val androidClientId = (System.getenv("WATEERA_GOOGLE_ANDROID_CLIENT_ID")
            ?: (project.findProperty("WATEERA_GOOGLE_ANDROID_CLIENT_ID") as? String)
            ?: "").trim()
        val pushRelayUrl = (System.getenv("WATEERA_PUSH_RELAY_URL")
            ?: (project.findProperty("WATEERA_PUSH_RELAY_URL") as? String)
            ?: "").trim()

        val reversedRedirectScheme = if (androidClientId.endsWith(".apps.googleusercontent.com")) {
            "com.googleusercontent.apps." + androidClientId.removeSuffix(".apps.googleusercontent.com")
        } else {
            "com.wateera.app.auth"
        }
        manifestPlaceholders["appAuthRedirectScheme"] = reversedRedirectScheme

        buildConfigField("String", "WATEERA_GOOGLE_WEB_CLIENT_ID", "\"$webClientId\"")
        buildConfigField("String", "WATEERA_GOOGLE_ANDROID_CLIENT_ID", "\"$androidClientId\"")
        buildConfigField("String", "WATEERA_PUSH_RELAY_URL", "\"$pushRelayUrl\"")
    }

    androidResources {
        localeFilters += listOf("ar-rEG", "ar", "en", "fr", "tr", "id", "ur")
        generateLocaleConfig = true
    }

    signingConfigs {
        val ksPath = System.getenv("SIGNING_KEYSTORE_PATH")
        if (!ksPath.isNullOrBlank() && file(ksPath).exists()) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = System.getenv("SIGNING_KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("SIGNING_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Fail-closed: NEVER assign debug signingConfig to release builds.
            val releaseSign = signingConfigs.findByName("release")
            if (releaseSign != null) {
                signingConfig = releaseSign
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
        warningsAsErrors = false
        htmlReport = true
        xmlReport = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.animation.ExperimentalSharedTransitionApi",
            "-opt-in=androidx.compose.foundation.layout.ExperimentalLayoutApi"
        )
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_stability.conf"))
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

gradle.taskGraph.whenReady {
    val requiresReleaseKeystore = allTasks.any { task ->
        task.project == project && (
            task.name.equals("assembleRelease", ignoreCase = true) ||
                task.name.equals("packageRelease", ignoreCase = true) ||
                task.name.equals("bundleRelease", ignoreCase = true)
            )
    }
    if (requiresReleaseKeystore && android.signingConfigs.findByName("release") == null) {
        throw GradleException(
            "Fail-closed release guardrail: SIGNING_KEYSTORE_PATH is missing or invalid. " +
                "Refusing to produce an unsigned or debug-signed release artifact."
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.browser)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    implementation(libs.androidx.biometric)
    implementation(libs.androidx.biometric.compose)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.google.identity.googleid)
    implementation(libs.play.services.auth)
    implementation(libs.openid.appauth)
    implementation(libs.firebase.messaging)

    implementation(libs.tink.android)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}
