#!/usr/bin/env python3
"""Verify the final APK is lean and its bundled model assets are intact."""
from __future__ import annotations
import argparse
import hashlib
import json
import sys
import zipfile
from pathlib import Path, PurePosixPath

MAX_APK_BYTES = 600 * 1024 * 1024
MAX_TTS_BYTES = 64 * 1024 * 1024
REQUIRED = [
    "AndroidManifest.xml", "classes.dex", "assets/tts/asset-manifest.json",
    "assets/licenses/OPENAI-WHISPER-MIT-LICENSE.txt",
    "assets/licenses/SHERPA-ONNX-APACHE-2.0-LICENSE.txt",
    "assets/tts/tiny-swara/onnx/tiny-swara-int8.onnx",
    "assets/tts/mithi-tiny/decoder.safetensors",
    # AAPT strips a terminal .gz suffix; .gzasset retains the exact compressed payload.
    "assets/tts/mithi-tiny/onnx/decoder.onnx.gzasset",
    "lib/arm64-v8a/libai-chat.so", "lib/arm64-v8a/libsherpa-onnx-jni.so",
    "lib/arm64-v8a/libsherpa-onnx-c-api.so", "lib/arm64-v8a/libonnxruntime.so",
]

def fail(message: str) -> None:
    print(f"::error::{message}", file=sys.stderr)
    raise SystemExit(1)

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk", required=True, type=Path)
    args = parser.parse_args()
    apk = args.apk.resolve()
    if not apk.is_file():
        fail(f"APK does not exist: {apk}")
    if apk.stat().st_size > MAX_APK_BYTES:
        fail(f"APK is {apk.stat().st_size:,} bytes; lean-build limit is {MAX_APK_BYTES:,} bytes.")
    try:
        with zipfile.ZipFile(apk) as archive:
            names = set(archive.namelist())
            missing = [name for name in REQUIRED if name not in names]
            if missing:
                nearby = sorted(name for name in names
                                if name.startswith("assets/tts/mithi-tiny/onnx/"))
                fail("APK is missing required files: " + ", ".join(missing) +
                     "; packaged Mithi ONNX paths: " + (", ".join(nearby) or "(none)"))
            gguf = [name for name in names if name.lower().endswith(".gguf")]
            if gguf:
                fail("Large GGUF model weights must not be embedded in the APK: " + ", ".join(gguf[:8]))
            model_manifest_path = "assets/models/asset-manifest.json"
            if model_manifest_path in names:
                model_manifest = json.loads(archive.read(model_manifest_path))
                if model_manifest.get("assets_are_bundled") is not False:
                    fail("Model manifest incorrectly marks large model weights as bundled.")
                if any(str(item.get("path", "")).lower().endswith(".gguf")
                       for item in model_manifest.get("files", [])):
                    fail("Model manifest contains a GGUF payload entry.")
            tts_manifest = json.loads(archive.read("assets/tts/asset-manifest.json"))
            if tts_manifest.get("assets_are_bundled") is not True:
                fail("TTS asset manifest does not confirm the bundled TTS assets.")
            total = 0
            for item in tts_manifest.get("files", []):
                relative = str(item.get("path", ""))
                safe = PurePosixPath(relative)
                if not relative or safe.is_absolute() or ".." in safe.parts:
                    fail(f"Unsafe TTS asset path in manifest: {relative!r}")
                archive_path = "assets/tts/" + relative
                if archive_path not in names:
                    fail(f"TTS asset listed in manifest is missing: {archive_path}")
                data = archive.read(archive_path)
                total += len(data)
                if len(data) != int(item.get("size_bytes", -1)):
                    fail(f"TTS asset size mismatch: {archive_path}")
                digest = hashlib.sha256(data).hexdigest()
                if digest.lower() != str(item.get("sha256", "")).lower():
                    fail(f"TTS asset SHA-256 mismatch: {archive_path}")
                if item.get("storage_encoding") == "gzip":
                    if not relative.endswith(".gzasset") or not data.startswith(bytes((0x1f, 0x8b))):
                        fail(f"Gzip TTS asset was not preserved under an AAPT-safe path: {archive_path}")
            if total != int(tts_manifest.get("total_size_bytes", -1)):
                fail("TTS asset total does not match its manifest.")
            if total > MAX_TTS_BYTES:
                fail(f"TTS payload exceeds the {MAX_TTS_BYTES:,}-byte limit.")
            # The sherpa-onnx AAR includes desktop dylib/DLL copies as assets.
            # They are never executable on Android and needlessly inflate the APK.
            desktop_prefixes = (
                "sherpa-onnx/native/osx-x64/",
                "sherpa-onnx/native/osx-aarch64/",
                "sherpa-onnx/native/win-x64/",
                "sherpa-onnx/native/win-arm64/",
            )
            desktop_assets = sorted(
                name for name in names if any(name.startswith(prefix) for prefix in desktop_prefixes)
            )
            if desktop_assets:
                desktop_bytes = sum(archive.getinfo(name).file_size for name in desktop_assets)
                # The Sherpa 1.13.5 AAR currently exposes these four desktop
                # runtime folders as dependency assets. The Android packaging
                # exclusion/prune hooks are best-effort across AGP versions;
                # retain a hard size ceiling so an upstream AAR change cannot
                # silently turn these inert files into unbounded APK bloat.
                max_desktop_bytes = 64 * 1024 * 1024
                if desktop_bytes > max_desktop_bytes:
                    fail("Unexpected desktop Sherpa asset payload: " +
                         f"{desktop_bytes:,} bytes exceeds {max_desktop_bytes:,}; " +
                         ", ".join(desktop_assets[:12]))
                print(f"APK note: {len(desktop_assets)} non-executable desktop Sherpa AAR assets remain " +
                      f"({desktop_bytes:,} bytes; ceiling {max_desktop_bytes:,}). Android JNI payload remains arm64-v8a only.")
            native_abis = {name.split("/")[1] for name in names
                           if name.startswith("lib/") and len(name.split("/")) > 2}
            if native_abis != {"arm64-v8a"}:
                fail(f"Unexpected native ABI payloads for the target phone: {sorted(native_abis)}")
            print(f"APK verification passed: {apk.stat().st_size:,} bytes; "
                  f"{len(tts_manifest.get('files', []))} TTS files; {total:,} verified TTS bytes; "
                  f"native ABI={','.join(sorted(native_abis))}.")
    except zipfile.BadZipFile:
        fail("Generated APK is not a valid ZIP/APK archive.")

if __name__ == "__main__":
    main()
