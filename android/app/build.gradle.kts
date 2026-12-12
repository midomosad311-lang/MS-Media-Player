import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

val appVersionName = "4.1"

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun signingProp(propKey: String, envKey: String): String? =
    System.getenv(envKey)?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty(propKey)?.takeIf { it.isNotBlank() }

fun escapedBuildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.msmedia.player"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.msmedia.player"
        minSdk = 23
        targetSdk = 37
        versionCode = 41
        versionName = appVersionName
        vectorDrawables.useSupportLibrary = true
        val ytApiKey = signingProp("msmp.youtube.apiKey", "MSMP_YOUTUBE_API_KEY").orEmpty()
        buildConfigField("String", "YOUTUBE_API_KEY", escapedBuildConfigString(ytApiKey))
    }

    androidResources {
        localeFilters += listOf("en", "ar", "fr", "it", "es", "pt", "tr")
    }

    signingConfigs {
        create("release") {
            val storeFilePath = signingProp("msmp.signing.storeFile", "MSMP_SIGNING_STORE_FILE")
                ?: "release.keystore"
            val ksFile = rootProject.file(storeFilePath)
            val ksPassword = signingProp("msmp.signing.storePassword", "MSMP_SIGNING_STORE_PASSWORD")
            val alias = signingProp("msmp.signing.keyAlias", "MSMP_SIGNING_KEY_ALIAS")
            val aliasPassword = signingProp("msmp.signing.keyPassword", "MSMP_SIGNING_KEY_PASSWORD")
            if (ksFile.exists() && !ksPassword.isNullOrBlank() && !alias.isNullOrBlank() && !aliasPassword.isNullOrBlank()) {
                storeFile = ksFile
                storePassword = ksPassword
                keyAlias = alias
                keyPassword = aliasPassword
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ""
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module"
            )
        }
        jniLibs {
            useLegacyPackaging = false
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.documentfile)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.hls)
    implementation(libs.androidx.media3.dash)
    implementation(libs.androidx.media3.rtsp)
    implementation(libs.androidx.media3.smoothstreaming)
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.androidx.media3.datasource.rtmp)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.session)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.newpipe.extractor) {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
        exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-core")
    }

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
}

// ---------------------------------------------------------------------------
// Publishing helpers: keep release/, debugging/ and dist/ up to date after a
// build so no one has to hunt inside app/build/outputs for the APK.
// ---------------------------------------------------------------------------
val releaseApkName = "M S Media Player $appVersionName Release.apk"
val debugApkName = "M S Media Player $appVersionName Debug.apk"

val copyReleaseApk = tasks.register<Copy>("copyReleaseApk") {
    description = "Copies the release APK to android/release."
    mustRunAfter("packageRelease")
    from(layout.buildDirectory.dir("outputs/apk/release")) {
        include("*.apk")
        exclude("*-unsigned.apk")
    }
    into(rootProject.layout.projectDirectory.dir("release"))
    rename { releaseApkName }
}

val copyReleaseToDist = tasks.register<Copy>("copyReleaseToDist") {
    description = "Copies the release APK to android/dist."
    dependsOn(copyReleaseApk)
    from(rootProject.layout.projectDirectory.dir("release"))
    include(releaseApkName)
    into(rootProject.layout.projectDirectory.dir("dist"))
}

val copyDebugApk = tasks.register<Copy>("copyDebugApk") {
    description = "Copies the debug APK to android/debugging."
    mustRunAfter("packageDebug")
    from(layout.buildDirectory.dir("outputs/apk/debug")) {
        include("*.apk")
    }
    into(rootProject.layout.projectDirectory.dir("debugging"))
    rename { debugApkName }
}

val copyDebugToDist = tasks.register<Copy>("copyDebugToDist") {
    description = "Copies the debug APK to android/dist."
    dependsOn(copyDebugApk)
    from(rootProject.layout.projectDirectory.dir("debugging"))
    include(debugApkName)
    into(rootProject.layout.projectDirectory.dir("dist"))
}

tasks.matching { it.name == "assembleRelease" }.configureEach {
    finalizedBy(copyReleaseToDist)
}

tasks.matching { it.name == "assembleDebug" }.configureEach {
    finalizedBy(copyDebugToDist)
}

tasks.register("publishApks") {
    description = "Builds both APKs and copies them into release/, debugging/ and dist/."
    group = "publishing"
    dependsOn(copyReleaseToDist, copyDebugToDist)
}
