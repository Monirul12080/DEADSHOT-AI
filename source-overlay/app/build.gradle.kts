plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.deadshot.ai"
    compileSdk = 36
    ndkVersion = "29.0.13113456"
    defaultConfig {
        applicationId = "com.deadshot.ai"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk { abiFilters += listOf("arm64-v8a") }
        externalNativeBuild {
            cmake {
                arguments += listOf("-DANDROID_PLATFORM=android-30", "-DGGML_NATIVE=OFF",
                    "-DGGML_OPENMP=OFF", "-DGGML_LLAMAFILE=OFF", "-DLLAMA_OPENSSL=OFF",
                    "-DLLAMA_BUILD_TESTS=OFF", "-DLLAMA_BUILD_EXAMPLES=OFF",
                    "-DLLAMA_BUILD_SERVER=OFF", "-DLLAMA_BUILD_COMMON=ON")
            }
        }
    }
    externalNativeBuild {
        cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.31.6" }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    androidResources {
        // .gzasset avoids AAPT's terminal .gz rewriting while retaining the upstream gzip bytes.
        noCompress += listOf("gguf", "gzasset")
        // Sherpa's AAR also publishes desktop ONNX runtime binaries as assets.
        // Keep Android arm64 JNI libraries under lib/arm64-v8a; exclude only desktop asset copies.
        ignoreAssetsPatterns += listOf(
            "sherpa-onnx/native/osx-x64/*",
            "sherpa-onnx/native/osx-aarch64/*",
            "sherpa-onnx/native/win-x64/*",
            "sherpa-onnx/native/win-arm64/*"
        )
    }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
// Sherpa-ONNX publishes Android JNI libraries plus desktop runtime copies as
// AAR assets. androidResources.ignoreAssetsPatterns alone does not remove AAR
// assets from the merged asset tree on every AGP version, so prune the four
// non-Android folders after mergeDebugAssets and before compressDebugAssets.
val pruneDesktopSherpaAssets by tasks.registering {
    dependsOn(tasks.named("mergeDebugAssets"))
    doLast {
        val mergedAssets = layout.buildDirectory.dir("intermediates/merged_assets").get().asFile
        if (!mergedAssets.isDirectory) {
            throw GradleException("Merged Android asset directory was not produced: $mergedAssets")
        }
        val desktopPrefixes = listOf(
            "sherpa-onnx/native/osx-x64/",
            "sherpa-onnx/native/osx-aarch64/",
            "sherpa-onnx/native/win-x64/",
            "sherpa-onnx/native/win-arm64/"
        )
        val desktopFiles = fileTree(mergedAssets).matching {
            desktopPrefixes.forEach { prefix -> include("**/$prefix**") }
        }.files
        var removed = 0
        desktopFiles.forEach { file ->
            if (file.isFile) {
                if (!file.delete()) {
                    throw GradleException("Could not remove non-Android Sherpa asset: $file")
                }
                removed++
            }
        }
        logger.lifecycle("DEADSHOT APK optimisation: removed $removed desktop-only Sherpa asset files.")
    }
}

tasks.matching { it.name == "compressDebugAssets" }.configureEach {
    dependsOn(pruneDesktopSherpaAssets)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.05.00"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation("com.github.k2-fsa:sherpa-onnx:1.13.5") {
        exclude(group = "com.github.k2-fsa.sherpa-onnx", module = "sherpa-onnx-jvm")
    }
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
}
