#!/usr/bin/env python3
"""Fetch pinned, licence-permitted compact TTS model assets into the APK assets folder.

The script intentionally bundles model/data files only. It does not claim that a
native Android inference adapter exists for either model; runtime readiness is
tracked separately in the generated manifest.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import sys
import urllib.error
import urllib.request
from pathlib import Path

TINY_REPO = "Xeven7/tiny-swara"
TINY_REV = "9432a340c46249c8acae4ff4b062d46b9cbd1991"
TINY_FILES = [
    "onnx/tiny-swara-int8.onnx",
    "config.json",
    "inventory.json",
    "lexicon.json",
    "tiny_voca/text.py",
    "tiny_voca/__init__.py",
    "inference.py",
]
TINY_MODEL_SHA256 = "f3080233715cf22ebf519cfc1f81a8ebe4c937c0cdce0285b2cf51998c64eabb"

MITHI_REPO = "Oomni/mithi-tiny"
MITHI_ROOT_REV = "b56ed156bbcbd059bc70985542c01c16ed1d06ef"
MITHI_ONNX_REV = "7015ece3e202cac76dfb12e1c73bf8225570666a"
MITHI_ROOT_FILES = [
    "LICENSE", "README.md", "chars.json", "config.json",
    "decoder.safetensors", "voices.safetensors",
    "word_encoder.safetensors", "writer.safetensors",
]
MITHI_ONNX_FILES = [
    "onnx/decoder.onnx.gz", "onnx/depth.bin.gz", "onnx/depth.json",
    "onnx/files.json", "onnx/mithi.json", "onnx/old2new.npy.gz",
    "onnx/reader.onnx.gz", "onnx/spiece.model.gz", "onnx/voices.json",
    "onnx/word_encoder.onnx.gz", "onnx/writer_kv.onnx.gz",
    "onnx/writer_mem.onnx.gz",
]
MAX_TOTAL_BYTES = 48 * 1024 * 1024
USER_AGENT = "DEADSHOT-AI-TTS-AssetBundler/1.0"


def fail(message: str) -> None:
    print(f"::error::{message}", file=sys.stderr)
    raise SystemExit(1)


def fetch(url: str, destination: Path, expected_sha256: str | None = None) -> dict:
    destination.parent.mkdir(parents=True, exist_ok=True)
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    try:
        with urllib.request.urlopen(request, timeout=90) as response:
            data = response.read(MAX_TOTAL_BYTES + 1)
    except (OSError, urllib.error.URLError) as exc:
        fail(f"Could not fetch pinned TTS asset {url}: {exc}")
    if len(data) > MAX_TOTAL_BYTES:
        fail(f"TTS asset exceeds the safety size limit: {url}")
    digest = hashlib.sha256(data).hexdigest()
    if expected_sha256 and digest.lower() != expected_sha256.lower():
        fail(f"SHA-256 mismatch for {url}: got {digest}")
    destination.write_bytes(data)
    return {"path": "", "size_bytes": len(data), "sha256": digest}


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--app-module", required=True, type=Path)
    args = parser.parse_args()
    app_module = args.app_module.resolve()
    if not (app_module / "build.gradle.kts").is_file():
        fail(f"Android app module not found: {app_module}")
    assets = app_module / "src" / "main" / "assets" / "tts"
    if assets.exists():
        # Only replace our generated TTS directory, never user or app assets.
        import shutil
        shutil.rmtree(assets)
    assets.mkdir(parents=True, exist_ok=True)

    files: list[dict] = []
    total = 0
    for relative in TINY_FILES:
        url = f"https://huggingface.co/{TINY_REPO}/resolve/{TINY_REV}/{relative}"
        target = assets / "tiny-swara" / relative
        expected = TINY_MODEL_SHA256 if relative == "onnx/tiny-swara-int8.onnx" else None
        entry = fetch(url, target, expected)
        entry["path"] = target.relative_to(assets).as_posix()
        entry["model"] = "tiny-swara"
        entry["source_revision"] = TINY_REV
        files.append(entry)
        total += entry["size_bytes"]

    # Include the canonical Apache-2.0 text for the tiny-swara model metadata.
    tiny_license = assets / "tiny-swara" / "APACHE-2.0.txt"
    entry = fetch("https://www.apache.org/licenses/LICENSE-2.0.txt", tiny_license)
    entry["path"] = tiny_license.relative_to(assets).as_posix()
    entry["model"] = "tiny-swara"
    entry["source_revision"] = TINY_REV
    files.append(entry)
    total += entry["size_bytes"]

    for relative in MITHI_ROOT_FILES:
        url = f"https://huggingface.co/{MITHI_REPO}/resolve/{MITHI_ROOT_REV}/{relative}"
        target = assets / "mithi-tiny" / relative
        entry = fetch(url, target)
        entry["path"] = target.relative_to(assets).as_posix()
        entry["model"] = "mithi-tiny"
        entry["source_revision"] = MITHI_ROOT_REV
        files.append(entry)
        total += entry["size_bytes"]

    for relative in MITHI_ONNX_FILES:
        url = f"https://huggingface.co/{MITHI_REPO}/resolve/{MITHI_ONNX_REV}/{relative}"
        target = assets / "mithi-tiny" / relative
        entry = fetch(url, target)
        entry["path"] = target.relative_to(assets).as_posix()
        entry["model"] = "mithi-tiny"
        entry["source_revision"] = MITHI_ONNX_REV
        files.append(entry)
        total += entry["size_bytes"]

    if total > MAX_TOTAL_BYTES:
        fail(f"Bundled TTS assets total {total} bytes, exceeding {MAX_TOTAL_BYTES} bytes.")

    manifest = {
        "schema_version": 1,
        "total_size_bytes": total,
        "assets_are_bundled": True,
        "runtime_status": {
            "tiny_swara": "ASSET_BUNDLED_NATIVE_FRONTEND_AND_ONNX_ADAPTER_VALIDATION_REQUIRED",
            "mithi_tiny": "ASSET_BUNDLED_PUBLISHED_ONNX_FILES_ARE_BROWSER_DEMO_NATIVE_ADAPTER_REQUIRED",
        },
        "models": [
            {
                "id": "tiny-swara",
                "name": "tiny-swara INT8",
                "language": ["bn"],
                "license": "Apache-2.0",
                "voices": ["BF", "BM"],
                "model_asset": "tiny-swara/onnx/tiny-swara-int8.onnx",
                "known_model_sha256": TINY_MODEL_SHA256,
                "source": f"https://huggingface.co/{TINY_REPO}/tree/{TINY_REV}",
            },
            {
                "id": "mithi-tiny",
                "name": "Mithi Tiny",
                "language": ["bn", "en", "hi", "gu", "kn", "ml", "mr", "or", "pa", "ta", "te"],
                "license": "Apache-2.0",
                "voices": ["satvik", "charvi"],
                "model_asset": "mithi-tiny/",
                "source": f"https://huggingface.co/{MITHI_REPO}/tree/{MITHI_ROOT_REV}",
                "onnx_demo_source_revision": MITHI_ONNX_REV,
                "note": "The published ONNX folder is documented as browser-demo assets; it is not represented as a validated Android runtime.",
            },
        ],
        "files": files,
        "notice": "Model weights and code remain under their upstream licences. Keep this manifest and upstream licence/credit files with redistributed copies.",
    }
    (assets / "asset-manifest.json").write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    print(f"Bundled {len(files)} pinned TTS files ({total / (1024 * 1024):.2f} MiB) into {assets}")


if __name__ == "__main__":
    main()
