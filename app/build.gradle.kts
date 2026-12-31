plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Único lugar onde a versão do app é definida. O nome do APK e o CI derivam daqui.
val appVersionName = "5.0.1"
val appVersionCode = 19

// Assinatura fixa: sem ela, o Android recusa instalar uma versão por cima da outra.
val signingStoreFile = providers.environmentVariable("SIGNING_STORE_FILE").orNull?.takeIf(String::isNotBlank)
val signingPassword = providers.environmentVariable("SIGNING_PASSWORD").orNull?.takeIf(String::isNotBlank)
val signingKeyAlias = "colina-news"
val hasFixedSigning = signingStoreFile != null && signingPassword != null

base.archivesName.set("Colina_News_v$appVersionName" + if (hasFixedSigning) "" else "-SEM_ASSINATURA_FIXA")

android {
    namespace = "br.com.crvg.newsapp"
    compileSdk = 35
    defaultConfig {
        applicationId = "br.com.crvg.newsapp"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
    }
    signingConfigs {
        if (hasFixedSigning) create("fixed") {
            storeFile = file(signingStoreFile!!)
            storePassword = signingPassword
            keyAlias = signingKeyAlias
            keyPassword = signingPassword
        }
    }
    // Cópia de reserva dos jogos dentro do APK; a versão atual vem do GitHub.
    sourceSets["main"].assets.srcDir(rootProject.file("dados"))
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (hasFixedSigning) "fixed" else "debug")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
    }
    lint {
        abortOnError = true
        error += "NewApi"
        checkReleaseBuilds = false
    }
}
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    implementation(libs.core.splashscreen)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.work.runtime.ktx)
    implementation(libs.okhttp)
    implementation(libs.jsoup)
    implementation(libs.coil.compose)
    implementation(libs.telephoto)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
