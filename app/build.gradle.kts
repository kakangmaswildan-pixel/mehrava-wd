import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.mumtaziawildan.mehrava"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.mumtaziawildan.mehrava"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val localProperties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            localPropertiesFile.inputStream().use { stream ->
                localProperties.load(stream)
            }
        }

        val mapsApiKey = localProperties.getProperty("MAPS_API_KEY") ?: "AIzaSyCsqSJvCyy2zmEIoBXVcpoA3wZ5FRFsdCg"
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")

        val supabaseUrl = localProperties.getProperty("SUPABASE_URL") ?: "https://zxawaumdwsjkileucdqc.supabase.co"
        val supabaseAnonKey = localProperties.getProperty("SUPABASE_ANON_KEY") ?: "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp4YXdhdW1kd3Nqa2lsZXVjZHFjIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTczNTU3MzgsImV4cCI6MjExMjkzMTczOH0.kRTR5wFslMsMbrackI6ETp2SudVdAvV1-iFy6Vmh7eY"
        val supabaseBucket = localProperties.getProperty("SUPABASE_BUCKET") ?: "mehrava-services"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")
        buildConfigField("String", "SUPABASE_BUCKET", "\"$supabaseBucket\"")
    }

    signingConfigs {
        create("release") {
            storeFile = file("${System.getProperty("user.home")}/.android/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.material)

    // Firebase
    implementation(platform(libs.firebaseBom))
    implementation(libs.firebaseAuth)
    implementation(libs.firebaseFirestore)
    implementation(libs.firebaseStorage)

    // Glide
    implementation(libs.glide)
    annotationProcessor(libs.glideCompiler)

    // Coroutines & Lifecycle
    implementation(libs.coroutinesAndroid)
    implementation(libs.coroutinesPlayServices)
    implementation(libs.lifecycleViewModelKtx)
    implementation(libs.lifecycleLiveDataKtx)

    // Google Maps & Location & Places
    implementation(libs.playServicesMaps)
    implementation(libs.playServicesLocation)
    implementation(libs.places)

    // OkHttp
    implementation(libs.okhttp)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}