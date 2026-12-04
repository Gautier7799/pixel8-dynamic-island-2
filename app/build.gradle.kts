plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.novaisland.pro"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.novaisland.pro"
        minSdk = 28
        targetSdk = 34
        // Every published APK used to carry versionCode 21, so a new build looked identical to the
        // old one and could not be told apart after installing. The CI run number makes each one
        // strictly newer, and the number is shown in the app.
        val build = (System.getenv("GITHUB_RUN_NUMBER") ?: "21").toInt()
        versionCode = build
        versionName = "3.1.$build"
        val sha = System.getenv("GITHUB_SHA")?.take(7) ?: "local"
        buildConfigField("String", "GIT_SHA", "\"$sha\"")
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    signingConfigs {
        // Public debug key committed so every CI build shares one signature and installs over
        // the previous one. Not intended for Play distribution.
        getByName("debug") {
            storeFile = file("../debug.keystore")
            storePassword = "novaisland"
            keyAlias = "novaisland"
            keyPassword = "novaisland"
        }
        create("release") {
            val injected = System.getenv("NOVA_KEYSTORE_PATH")
            storeFile = file(injected ?: "../debug.keystore")
            storePassword = System.getenv("NOVA_KEYSTORE_PASSWORD") ?: "novaisland"
            keyAlias = System.getenv("NOVA_KEY_ALIAS") ?: "novaisland"
            keyPassword = System.getenv("NOVA_KEY_PASSWORD") ?: "novaisland"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            // CI can inject a private release key; without it the committed key keeps the
            // signature stable so every published APK installs over the previous one.
            signingConfig = signingConfigs.getByName("release")
        }
    }
    testOptions { unitTests.isReturnDefaultValues = true }
    buildFeatures { compose = true; buildConfig = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.8" }
}
dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    // Shizuku gives the app the shell's rights for the two features that need them: privacy
    // indicators and hiding the status bar. Both degrade to "unavailable" without it.
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    testImplementation("junit:junit:4.13.2")
}
