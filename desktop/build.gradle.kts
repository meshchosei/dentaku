import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
}

// Version kommt aus der Android-App (eine Quelle der Wahrheit)
val appVersionName: String = Regex("versionName = \"([^\"]+)\"")
    .find(rootProject.file("app/build.gradle.kts").readText())!!.groupValues[1]

// Gemeinsamer Code: Rechenwerk, Einstellungen, Töne und die komplette Compose-Oberfläche aus :app.
// Ausgeschlossen sind nur die Android-Teile.
val sharedSources = rootProject.file("app/src/main/java")
sourceSets {
    main {
        kotlin.srcDir(sharedSources)
        kotlin.srcDir(layout.buildDirectory.dir("generated/buildconfig"))
        kotlin.exclude(
            "de/ahgh/dentaku/MainActivity.kt",
            "de/ahgh/dentaku/CalcViewModel.kt",
            "de/ahgh/dentaku/sound/AudioTrackPlayer.kt",
            "de/ahgh/dentaku/settings/SharedPrefsStore.kt",
            "de/ahgh/dentaku/ui/CalculatorScreen.kt",
            // Bluetooth-Bon-Drucker (Android-BLE); Treiber, Registry, Renderer und PrinterPrefs bleiben gemeinsam
            "de/ahgh/dentaku/ui/PrinterDialog.kt",
            "de/ahgh/dentaku/printer/AndroidBleTransport.kt",
            "de/ahgh/dentaku/printer/PrinterScanner.kt",
            "de/ahgh/dentaku/printer/PrinterController.kt",
        )
    }
}

// BuildConfig wie auf Android (AppDrawer zeigt BuildConfig.VERSION_NAME)
val generateBuildConfig by tasks.registering {
    val out = layout.buildDirectory.file("generated/buildconfig/de/ahgh/dentaku/BuildConfig.kt")
    inputs.property("version", appVersionName)
    outputs.file(out)
    doLast {
        out.get().asFile.apply { parentFile.mkdirs() }.writeText(
            "package de.ahgh.dentaku\n\n/** Generiert aus app/build.gradle.kts. */\nobject BuildConfig {\n" +
                "    const val VERSION_NAME = \"$appVersionName\"\n}\n"
        )
    }
}
tasks.withType<KotlinCompile>().configureEach {
    dependsOn(generateBuildConfig)
    kotlinOptions.jvmTarget = "17"
}
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    testImplementation(libs.junit)
}

compose.desktop {
    application {
        mainClass = "de.ahgh.dentaku.desktop.MainKt"
        // Lokal (Debian) festes JDK 21, sonst (z. B. Windows-CI) das JDK, mit dem Gradle läuft
        File("/usr/lib/jvm/java-21-openjdk-amd64").takeIf { it.isDirectory }?.let { javaHome = it.path }
        // Release-Bundle mit ProGuard: entfernt ungenutzten Code (v. a. die große Material-Icons-Bibliothek)
        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-rules.pro"))
            obfuscate.set(false)
            optimize.set(false)    // Optimierung erzeugt mit Compose ungültigen Bytecode (VerifyError)
            version.set("7.4.2")   // 7.2.2 (Standard) liest keine JDK-21-Module
        }
        nativeDistributions {
            targetFormats(TargetFormat.AppImage, TargetFormat.Msi)
            packageName = "dentaku"
            packageVersion = appVersionName.let { if (it.count { c -> c == '.' } < 2) "$it.0" else it }
            description = "Ad-free Bauhaus tape calculator"
            vendor = "AHGH"
            copyright = "🄯2026 AHGH – GPL-3.0"
            licenseFile.set(rootProject.file("LICENSE"))
            modules("java.desktop", "java.instrument", "java.logging", "jdk.unsupported")
            linux {
                iconFile.set(project.file("packaging/dentaku.png"))
            }
            windows {
                iconFile.set(project.file("packaging/dentaku.ico"))
                menuGroup = "Dentaku"
                shortcut = true
                dirChooser = true
                upgradeUuid = "6f1d3c52-8b0e-4c7a-9a43-2d5e7b1f0a94"
            }
        }
    }
}
