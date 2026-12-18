import importlib.util
from pathlib import Path
import unittest

MODULE_PATH = Path(__file__).with_name("verify_apk.py")
SPEC = importlib.util.spec_from_file_location("verify_apk", MODULE_PATH)
assert SPEC is not None and SPEC.loader is not None
VERIFY = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(VERIFY)


class DesktopSherpaAssetTests(unittest.TestCase):
    def test_detects_windows_and_macos_native_payloads(self):
        names = {
            "sherpa-onnx/native/osx-aarch64/libonnxruntime.dylib",
            "sherpa-onnx/native/osx-x64/libsherpa-onnx-jni.dylib",
            "sherpa-onnx/native/win-arm64/onnxruntime.dll",
            "sherpa-onnx/native/win-x64/sherpa-onnx-jni.dll",
        }
        self.assertEqual(sorted(names), VERIFY.find_desktop_sherpa_assets(names))

    def test_preserves_android_arm64_libraries_and_other_assets(self):
        names = {
            "lib/arm64-v8a/libsherpa-onnx-jni.so",
            "lib/arm64-v8a/libonnxruntime.so",
            "assets/licenses/SHERPA-ONNX-APACHE-2.0-LICENSE.txt",
            "assets/tts/mithi-tiny/onnx/decoder.onnx.gzasset",
        }
        self.assertEqual([], VERIFY.find_desktop_sherpa_assets(names))

    def test_detects_new_desktop_folder_variants(self):
        names = {
            "sherpa-onnx/native/osx-universal/libfoo.dylib",
            "sherpa-onnx/native/win-x86/foobar.dll",
        }
        self.assertEqual(2, len(VERIFY.find_desktop_sherpa_assets(names)))


if __name__ == "__main__":
    unittest.main()
