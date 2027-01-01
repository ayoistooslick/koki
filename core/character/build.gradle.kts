plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Koki's skinned GLB is generated from the checked-in, standard-library-only
// Python source. Regenerate it when that source changes so local and CI APKs
// always contain the same comic-ink model.
val generateKokiCharacterModel by tasks.registering(Exec::class) {
    val generator = rootProject.file("tools/generate_koki_glb.py")
    val model = layout.projectDirectory.file("src/main/assets/models/koki.glb")
    inputs.file(generator)
    outputs.file(model)
    val python = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
    commandLine(python, generator.absolutePath)
}

val verifyKokiCharacterModel by tasks.registering(Exec::class) {
    val validator = rootProject.file("tools/validate_koki_glb.py")
    val model = layout.projectDirectory.file("src/main/assets/models/koki.glb")
    inputs.file(validator)
    inputs.file(model)
    dependsOn(generateKokiCharacterModel)
    val python = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
    commandLine(python, validator.absolutePath, model.asFile.absolutePath)
}

tasks.named("preBuild").configure {
    dependsOn(verifyKokiCharacterModel)
}

android {
    namespace = "com.koki.character"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    testImplementation("junit:junit:4.13.2")

    // Real-time physically based 3D rendering for Koki. Filament is used
    // directly through a TextureView so the same renderer works in the main
    // app and inside the circular floating overlay without a SurfaceView
    // z-order dependency. The Compose Canvas renderer remains the fallback.
    implementation("com.google.android.filament:filament-android:1.56.0")
    implementation("com.google.android.filament:gltfio-android:1.56.0")
}
