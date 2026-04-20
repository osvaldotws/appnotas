plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

val keystorePropertiesFile = rootProject.file("local.properties")
val keystoreProperties = com.android.build.gradle.internal.cxx.configure.gradleLocalProperties(rootDir, providers)

android {
    namespace = "com.example.notetakingapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.notetakingapp"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        // Enable vector drawables support
        vectorDrawables.useSupportLibrary = true
        
        // Multi-dex for devices with API < 21
        multiDexEnabled = true
    }

    signingConfigs {
        create("release") {
            storeFile = file(keystoreProperties.getProperty("storeFile", ""))
            storePassword = keystoreProperties.getProperty("storePassword", "")
            keyAlias = keystoreProperties.getProperty("keyAlias", "")
            keyPassword = keystoreProperties.getProperty("keyPassword", "")
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            
            // Enable crashlytics NDK reporting if needed
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
        isCoreLibraryDesugaringEnabled = true
    }
    
    kotlin {
        jvmToolchain(21)
    }
    
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    
    // Resolve dependency conflicts and packaging issues
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/LICENSE"
            excludes += "/META-INF/LICENSE.txt"
            excludes += "/META-INF/NOTICE"
            excludes += "/META-INF/NOTICE.txt"
            excludes += "/META-INF/INDEX.LIST"
            excludes += "META-INF/*.kotlin_module"
            excludes += "META-INF/versions/9/previous-compilation-data.bin"
        }
    }
    
    // Resolve dependency conflicts
    configurations.all {
        resolutionStrategy {
            // Force consistent annotation versions
            force("org.jetbrains:annotations:26.0.1")
            // Exclude old annotations-java5 in favor of newer annotations
            exclude(group = "org.jetbrains", module = "annotations-java5")
            
            // Force consistent Kotlin stdlib versions
            force("org.jetbrains.kotlin:kotlin-stdlib:2.1.0")
        }
    }
    
    // Lint options for production readiness
    lint {
        checkReleaseBuilds = true
        abortOnError = false
        warningsAsErrors = false
        disable += listOf("MissingTranslation", "ExtraTranslation")
    }
}

dependencies {
    // Core Library Desugaring for Java 8+ APIs on older devices
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")
    
    // Core Android - Latest stable versions
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.coordinatorlayout:coordinatorlayout:1.2.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")

    // Jetpack Compose (for modern UI components)
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Room Database - Latest version with better performance
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    implementation("androidx.room:room-paging:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Lifecycle & ViewModel - Latest versions
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")
    implementation("androidx.activity:activity-ktx:1.10.0")
    implementation("androidx.startup:startup-runtime:1.2.0")

    // RecyclerView with latest improvements
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.recyclerview:recyclerview-selection:1.1.0")

    // Coroutines - Latest stable
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.1")

    // WorkManager for background tasks (auto-backup, sync)
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.work:work-multiprocess:2.10.0")

    // Gson for JSON serialization
    implementation("com.google.code.gson:gson:2.11.0")

    // DataStore for preferences - Modern replacement for SharedPreferences
    implementation("androidx.datastore:datastore-preferences:1.1.2")
    implementation("androidx.datastore:datastore:1.1.2")

    // Biometric authentication - Latest stable
    implementation("androidx.biometric:biometric:1.4.0-alpha02")
    implementation("androidx.biometric:biometric-ktx:1.2.0-alpha05")

    // Security - Encrypted SharedPreferences and File encryption
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.security:security-app-authenticator:1.0.0")

    // Markdown support - Latest versions
    implementation("org.commonmark:commonmark:0.24.0")
    implementation("io.noties.markwon:core:4.6.2") {
        exclude(group = "com.atlassian.commonmark", module = "commonmark")
    }
    implementation("io.noties.markwon:ext-tables:4.6.2") {
        exclude(group = "com.atlassian.commonmark", module = "commonmark")
    }
    implementation("io.noties.markwon:ext-strikethrough:4.6.2") {
        exclude(group = "com.atlassian.commonmark", module = "commonmark")
    }
    implementation("io.noties.markwon:ext-tasklist:4.6.2") {
        exclude(group = "com.atlassian.commonmark", module = "commonmark")
    }
    implementation("io.noties.markwon:html:4.6.2") {
        exclude(group = "com.atlassian.commonmark", module = "commonmark")
    }
    implementation("io.noties.markwon:image-coil:4.6.2") {
        exclude(group = "com.atlassian.commonmark", module = "commonmark")
    }

    // Code syntax highlighting
    implementation("io.noties.markwon:syntax-highlight:4.6.2") {
        exclude(group = "com.atlassian.commonmark", module = "commonmark")
    }
    implementation("io.github.Rosemoe.sora-editor:editor:0.21.0")
    implementation("io.github.Rosemoe.sora-editor:language-textmate:0.21.0")

    // Image loading and processing - Coil 2.x with SVG support
    implementation("io.coil-kt:coil:2.7.0")
    implementation("io.coil-kt:coil-svg:2.7.0")
    implementation("io.coil-kt:coil-gif:2.7.0")

    // Google Drive API - Latest versions
    implementation("com.google.api-client:google-api-client-android:2.7.0")
    implementation("com.google.apis:google-api-services-drive:v3-rev20241027-2.0.0")
    implementation("com.google.auth:google-auth-library-oauth2-http:1.30.1")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    implementation("com.google.android.gms:play-services-base:18.5.0")

    // AI APIs (Retrofit for HTTP calls) - Latest versions
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.retrofit2:converter-scalars:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.squareup.okhttp3:okhttp-urlconnection:4.12.0")

    // PDF generation - iText7 with exclusions
    implementation("com.itextpdf:itext7-core:7.2.5") {
        exclude(group = "com.atlassian.commonmark", module = "commonmark")
    }

    // OCR - ML Kit Text Recognition (Latest)
    implementation("com.google.mlkit:text-recognition:16.0.1")
    // document-scanner removed - not available in public Maven repository

    // Swipe actions for RecyclerView
    implementation("it.xabaras.android:recyclerview-swipedecorator:1.4")

    // Date/time picker with Material Design 3
    implementation("com.maxkeppeler.sheets-compose-dialogs:core:1.3.0")
    implementation("com.maxkeppeler.sheets-compose-dialogs:date-time:1.3.0")

    // Chart library for statistics
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Navigation Component (for future modularization)
    implementation("androidx.navigation:navigation-fragment-ktx:2.8.5")
    implementation("androidx.navigation:navigation-ui-ktx:2.8.5")

    // Splash Screen API for Android 12+
    implementation("androidx.core:core-splashscreen:1.0.1")

    // CameraX for improved camera functionality (future enhancement)
    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")

    // Permissions handling
    implementation("com.google.accompanist:accompanist-permissions:0.36.0")

    // Testing - Latest versions
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    testImplementation("androidx.arch.core:core-testing:2.2.0")
    testImplementation("io.mockk:mockk:1.13.14")
    
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
