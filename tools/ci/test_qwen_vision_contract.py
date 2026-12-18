from pathlib import Path
import unittest


ROOT = Path(__file__).resolve().parents[2]
OVERLAY = ROOT / "source-overlay"


class QwenVisionIntegrationContractTests(unittest.TestCase):
    def read(self, relative):
        return (OVERLAY / relative).read_text(encoding="utf-8")

    def test_screen_capture_is_one_shot_and_non_exported(self):
        manifest = self.read("app/src/main/AndroidManifest.xml")
        self.assertIn('android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION', manifest)
        self.assertIn('android:name="com.deadshot.ai.core.device.OneShotScreenCaptureService"', manifest)
        self.assertIn('android:exported="false"', manifest)
        self.assertIn('android:foregroundServiceType="mediaProjection"', manifest)

    def test_local_multimodal_runtime_builds_mtmd(self):
        cmake = self.read("app/src/main/cpp/CMakeLists.txt")
        cpp = self.read("app/src/main/cpp/ai_chat.cpp")
        self.assertIn("set(LLAMA_BUILD_MTMD ON CACHE BOOL", cmake)
        self.assertIn("    mtmd", cmake)
        self.assertIn("Java_com_deadshot_ai_core_providers_QwenVisionNative_initializeProjector", cpp)
        self.assertIn("Java_com_deadshot_ai_core_providers_QwenVisionNative_processImagePrompt", cpp)

    def test_image_payload_is_bounded_and_jpeg_only(self):
        models = self.read("app/src/main/java/com/deadshot/ai/core/brain/BrainModels.kt")
        self.assertIn('require(mimeType == "image/jpeg")', models)
        self.assertIn("const val MAX_BYTES: Int = 2 * 1024 * 1024", models)

    def test_auto_image_routing_stays_local_and_confidential_never_cloud(self):
        router = self.read("app/src/main/java/com/deadshot/ai/core/brain/ModelRouter.kt")
        self.assertIn("ProviderMode.LOCAL_ONLY", router)
        self.assertIn("ProviderMode.CLOUD_ONLY", router)
        self.assertIn("request.image == null || provider.isLocal", router)
        self.assertIn("DataSensitivity.CONFIDENTIAL -> provider.isLocal", router)

    def test_owner_must_choose_local_or_cloud_analysis_separately(self):
        card = self.read("app/src/main/java/com/deadshot/ai/OneShotScreenVisionCard.kt")
        self.assertIn("ProviderMode.LOCAL_ONLY", card)
        self.assertIn("ProviderMode.CLOUD_ONLY", card)
        self.assertIn("captureLauncher.launch(projectionManager.createScreenCaptureIntent())", card)
        self.assertIn("capturedBytes?.fill(0)", card)

    def test_security_screen_shows_one_shot_vision_controls(self):
        main = self.read("app/src/main/java/com/deadshot/ai/MainActivity.kt")
        card = self.read("app/src/main/java/com/deadshot/ai/OneShotScreenVisionCard.kt")
        self.assertIn("OneShotScreenVisionCard(runtime = runtime", main)
        self.assertIn("downloadQwen35VisionProjector()", card)
        self.assertIn("QWEN VISION PROJECTOR", card)
        self.assertIn("projectorRefreshToken", card)

    def test_apk_remains_arm64_only_and_does_not_embed_gguf(self):
        gradle = self.read("app/build.gradle.kts")
        verifier = (ROOT / "tools/ci/verify_apk.py").read_text(encoding="utf-8")
        self.assertIn('abiFilters += listOf("arm64-v8a")', gradle)
        self.assertIn('if gguf:', verifier)
        self.assertIn('"lib/arm64-v8a/libai-chat.so"', verifier)


if __name__ == "__main__":
    unittest.main()
