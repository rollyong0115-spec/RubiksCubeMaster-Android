import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val min2phaseRevision = "4d183b9eff8119cac72bc50ef35a7d8990740e06"
val min2phaseFiles = listOf("CoordCube.java", "CubieCube.java", "Search.java", "Tools.java", "Util.java")
val generatedMin2phaseDir = layout.buildDirectory.dir("generated/min2phase/java")

android {
    namespace = "com.rollyong.rubiksmaster"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.rollyong.rubiksmaster"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
}

android.sourceSets.getByName("main").java.srcDir(generatedMin2phaseDir)

val fetchMin2phaseSources by tasks.registering {
    group = "build setup"
    description = "Downloads the pinned GPL-3.0 min2phase Java solver sources."
    outputs.dir(generatedMin2phaseDir)

    doLast {
        val packageDir = generatedMin2phaseDir.get().file("cs/min2phase").asFile
        packageDir.mkdirs()
        min2phaseFiles.forEach { fileName ->
            val output = packageDir.resolve(fileName)
            if (!output.exists() || output.length() == 0L) {
                val sourceUrl = "https://raw.githubusercontent.com/cs0x7f/min2phase/$min2phaseRevision/src/$fileName"
                logger.lifecycle("Fetching min2phase source: $fileName ($min2phaseRevision)")
                URL(sourceUrl).openStream().use { input ->
                    output.outputStream().use { outputStream -> input.copyTo(outputStream) }
                }
            }
        }
    }
}

tasks.configureEach {
    if (name.startsWith("compile") && (name.endsWith("Kotlin") || name.endsWith("JavaWithJavac"))) {
        dependsOn(fetchMin2phaseSources)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.core:core-ktx:1.19.1")

    implementation("androidx.camera:camera-core:1.6.2")
    implementation("androidx.camera:camera-camera2:1.6.2")
    implementation("androidx.camera:camera-lifecycle:1.6.2")
    implementation("androidx.camera:camera-view:1.6.2")
    implementation("androidx.exifinterface:exifinterface:1.4.2")

    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
