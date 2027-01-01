import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    js(IR) {
        browser()
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(libs.kmp.bigdecimal)
        }

        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }

        val desktopMain by getting
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

android {
    namespace = "se.sojo.calculator"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    // Release signing uses a local keystore.properties file that is never
    // committed. Without it, assembleRelease still builds an unsigned APK.
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    val keystoreProperties = Properties().apply {
        if (keystorePropertiesFile.exists()) {
            keystorePropertiesFile.inputStream().use { load(it) }
        }
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    defaultConfig {
        applicationId = "se.sojo.calculator"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 5
        versionName = "1.0.4"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

compose.desktop {
    application {
        mainClass = "se.sojo.calculator.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "Calculator"
            packageVersion = "1.0.4"
            description = "Calculator – by SOJO.se"
            vendor = "SOJO.se"

            // Platform icon files live in ../icons and are used for packaged
            // desktop builds.
            windows {
                iconFile.set(project.file("../icons/app.ico"))
                shortcut = true
                dirChooser = true
                menu = true
                menuGroup = "SOJO.se"
            }
            macOS {
                iconFile.set(project.file("../icons/app.icns"))
                dockName = "Calculator – by SOJO.se"
                bundleID = "se.sojo.calculator"

                // Signing and notarization are opt-in via environment variables so
                // no certificate names or Apple credentials are stored in the repo.
                val signingIdentity = providers.environmentVariable("CALCULATOR_MACOS_SIGNING_IDENTITY").orNull
                signing {
                    sign.set(!signingIdentity.isNullOrBlank())
                    if (!signingIdentity.isNullOrBlank()) {
                        identity.set(signingIdentity)
                    }
                }

                val notarizationAppleId = providers.environmentVariable("CALCULATOR_NOTARIZATION_APPLE_ID").orNull
                val notarizationPassword = providers.environmentVariable("CALCULATOR_NOTARIZATION_PASSWORD").orNull
                val notarizationTeamId = providers.environmentVariable("CALCULATOR_NOTARIZATION_TEAM_ID").orNull
                if (
                    !notarizationAppleId.isNullOrBlank() &&
                    !notarizationPassword.isNullOrBlank() &&
                    !notarizationTeamId.isNullOrBlank()
                ) {
                    notarization {
                        appleID.set(notarizationAppleId)
                        password.set(notarizationPassword)
                        teamID.set(notarizationTeamId)
                    }
                }
            }
            linux {
                iconFile.set(project.file("../icons/app.png"))
                // Debian/RPM package names must stay lowercase ASCII.
                packageName = "sojo-calculator"
                debMaintainer = "SOJO.se"
                // Freedesktop menu categories (Main;Additional) for the .desktop entry.
                menuGroup = "Utility;Calculator"
                // Required by rpmbuild when building packageRpm on Linux.
                rpmLicenseType = "MIT"
                shortcut = true
            }
        }
    }
}
