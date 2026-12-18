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
        // AAPT ignore patterns are filename globs; match desktop binary extensions
        // rather than directory paths so they work for transitive AAR assets too.
        ignoreAssetsPatterns += listOf("*.dylib", "*.dll")
    }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
// Sherpa-ONNX publishes desktop dylib/DLL copies as AAR assets. Keep the
// Android arm64 JNI libraries, but remove these non-Android runtime files before
// the asset compression task consumes the merged asset tree.
val pruneDesktopSherpaAssets by tasks.registering {
    dependsOn(tasks.named("mergeDebugAssets"))
    doLast {
        val buildRoot = layout.buildDirectory.get().asFile
        if (!buildRoot.isDirectory) {
            throw GradleException("Android build directory was not produced: $buildRoot")
        }

        val desktopFiles = fileTree(buildRoot).matching {
            include("**/*.dylib")
            include("**/*.dll")
        }.files.filter { file ->
            val normalized = file.invariantSeparatorsPath
            normalized.contains("/sherpa-onnx/native/") &&
                (normalized.endsWith(".dylib", ignoreCase = true) ||
                    normalized.endsWith(".dll", ignoreCase = true))
        }.distinct()

        desktopFiles.forEach { file ->
            if (!file.delete()) {
                throw GradleException("Could not remove desktop-only Sherpa asset: $file")
            }
        }
        logger.lifecycle(
            "DEADSHOT APK optimisation: removed ${desktopFiles.size} desktop-only Sherpa asset files."
        )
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
