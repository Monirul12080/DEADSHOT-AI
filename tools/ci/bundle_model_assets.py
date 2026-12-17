#!/usr/bin/env python3
"""Fetch and verify the three GGUF payloads bundled into DEADSHOT's APK.

The APK contains:
- Qwen3.5-2B Q4_K_M (Master Brain)
- LFM3-Omni-2B Q4_K_M (multimodal specialist)
- LFM3-Omni Q4_K_M mmproj (vision/audio encoder and speech codec)

Files are streamed to disk; they are never read into RAM as one large byte array.
The asset manifest records an immutable source revision and SHA-256 for every file.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

QWEN_REPO = "SoAIHQ/Qwen3.5-2B-GGUF"
QWEN_REV = "377fa65bb36aa83414de1ab3b40f6f15b0324cdc"
QWEN_FILE = "Qwen3.5-2B-Q4_K_M.gguf"
QWEN_SHA256 = "a8b50de00b780c0f3c16f07cb041a1ecd678b6e22fd8cde91e57fe4b5031523b"

LFM_REPO = "LiquidAI/LFM3-Omni-2B-GGUF"
LFM_REV = "d508b88f08a5b4286f2d2805a6a8d69a0ff44c72"
LFM_FILE = "LFM3-Omni-2B-Q4_K_M.gguf"
LFM_SHA256 = "9f8d30e9d4fd7a9349d586e077988229b3ca0a0e4ad730897563d1eccc9893e2"
LFM_MMPROJ_FILE = "mmproj-LFM3-Omni-2B-Q4_K_M.gguf"
LFM_MMPROJ_SHA256 = "0a746c0794782a16d4456b230c2a0b5888a2d94a6677211edbed7d7a4177a39a"

APACHE_LICENSE_URL = "https://www.apache.org/licenses/LICENSE-2.0.txt"
MAX_TOTAL_BYTES = 3_500 * 1024 * 1024
BUFFER_BYTES = 1024 * 1024
USER_AGENT = "DEADSHOT-AI-APK-Model-Bundler/1.0"

FILES = [
    {
        "model": "qwen35",
        "role": "master_brain",
        "repo": QWEN_REPO,
        "revision": QWEN_REV,
        "source_file": QWEN_FILE,
        "asset_path": "qwen35/" + QWEN_FILE,
        "url": f"https://huggingface.co/{QWEN_REPO}/resolve/{QWEN_REV}/{QWEN_FILE}",
        "sha256": QWEN_SHA256,
        "license": "Apache-2.0",
    },
    {
        "model": "lfm3_omni",
        "role": "multimodal_specialist",
        "repo": LFM_REPO,
        "revision": LFM_REV,
        "source_file": LFM_FILE,
        "asset_path": "lfm3-omni/" + LFM_FILE,
        "url": f"https://huggingface.co/{LFM_REPO}/resolve/{LFM_REV}/{LFM_FILE}",
        "sha256": LFM_SHA256,
        "license": "LFM Open License v1.0",
    },
    {
        "model": "lfm3_omni",
        "role": "multimodal_projector",
        "repo": LFM_REPO,
        "revision": LFM_REV,
        "source_file": LFM_MMPROJ_FILE,
        "asset_path": "lfm3-omni/" + LFM_MMPROJ_FILE,
        "url": f"https://huggingface.co/{LFM_REPO}/resolve/{LFM_REV}/{LFM_MMPROJ_FILE}",
        "sha256": LFM_MMPROJ_SHA256,
        "license": "LFM Open License v1.0",
    },
]


def fail(message: str) -> None:
    print(f"::error::{message}", file=sys.stderr)
    raise SystemExit(1)


def stream_fetch(url: str, destination: Path, expected_sha256: str) -> dict:
    destination.parent.mkdir(parents=True, exist_ok=True)
    partial = destination.with_suffix(destination.suffix + ".part")
    partial.unlink(missing_ok=True)
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    digest = hashlib.sha256()
    copied = 0
    start = time.monotonic()
    try:
        with urllib.request.urlopen(request, timeout=180) as response:
            with partial.open("wb") as target:
                while True:
                    block = response.read(BUFFER_BYTES)
                    if not block:
                        break
                    copied += len(block)
                    if copied > MAX_TOTAL_BYTES:
                        raise RuntimeError("Single asset exceeded the global model bundle safety limit.")
                    digest.update(block)
                    target.write(block)
                target.flush()
                os.fsync(target.fileno())
    except (OSError, urllib.error.URLError, RuntimeError) as exc:
        partial.unlink(missing_ok=True)
        fail(f"Could not fetch pinned model asset {url}: {exc}")

    actual_hash = digest.hexdigest()
    if actual_hash.lower() != expected_sha256.lower():
        partial.unlink(missing_ok=True)
        fail(f"SHA-256 mismatch for {url}: expected {expected_sha256}, received {actual_hash}")
    os.replace(partial, destination)
    seconds = max(time.monotonic() - start, 0.001)
    print(f"Verified {destination.name}: {copied:,} bytes in {seconds:.1f}s ({copied / seconds / 1024 / 1024:.1f} MiB/s)")
    return {"path": "", "size_bytes": copied, "sha256": actual_hash}


def fetch_license(url: str, destination: Path, expected_terms: tuple[str, ...]) -> dict:
    destination.parent.mkdir(parents=True, exist_ok=True)
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            data = response.read(256 * 1024)
    except (OSError, urllib.error.URLError) as exc:
        fail(f"Could not fetch model licence {url}: {exc}")
    text = data.decode("utf-8", errors="replace")
    if any(term.lower() not in text.lower() for term in expected_terms):
        fail(f"Licence content did not contain the expected identifying terms: {url}")
    destination.write_bytes(data)
    return {
        "path": "",
        "size_bytes": len(data),
        "sha256": hashlib.sha256(data).hexdigest(),
    }


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--app-module", required=True, type=Path)
    args = parser.parse_args()
    app_module = args.app_module.resolve()
    if not (app_module / "build.gradle.kts").is_file():
        fail(f"Android app module not found: {app_module}")

    asset_root = app_module / "src" / "main" / "assets" / "models"
    if asset_root.exists():
        import shutil
        shutil.rmtree(asset_root)
    asset_root.mkdir(parents=True, exist_ok=True)

    entries: list[dict] = []
    total = 0
    for spec in FILES:
        target = asset_root / spec["asset_path"]
        entry = stream_fetch(spec["url"], target, spec["sha256"])
        entry.update({k: spec[k] for k in ("model", "role", "repo", "revision", "source_file", "license")})
        entry["path"] = target.relative_to(asset_root).as_posix()
        entries.append(entry)
        total += entry["size_bytes"]

    # Preserve both upstream licence texts inside the model asset bundle.
    qwen_license_path = asset_root / "qwen35" / "LICENSE-Apache-2.0.txt"
    qwen_license = fetch_license(APACHE_LICENSE_URL, qwen_license_path, ("Apache License", "Version 2.0"))
    qwen_license.update({"path": "qwen35/LICENSE-Apache-2.0.txt", "model": "qwen35", "role": "license", "license": "Apache-2.0"})
    entries.append(qwen_license)
    total += qwen_license["size_bytes"]

    lfm_license_url = f"https://huggingface.co/{LFM_REPO}/resolve/{LFM_REV}/LICENSE"
    lfm_license_path = asset_root / "lfm3-omni" / "LICENSE-LFM-Open-License-v1.0.txt"
    lfm_license = fetch_license(lfm_license_url, lfm_license_path, ("LFM Open License", "Redistribution", "Commercial Use Limitation"))
    lfm_license.update({"path": "lfm3-omni/LICENSE-LFM-Open-License-v1.0.txt", "model": "lfm3_omni", "role": "license", "license": "LFM Open License v1.0"})
    entries.append(lfm_license)
    total += lfm_license["size_bytes"]

    if total > MAX_TOTAL_BYTES:
        fail(f"Bundled model assets total {total:,} bytes, above the {MAX_TOTAL_BYTES:,}-byte safety limit.")

    manifest = {
        "schema_version": 2,
        "assets_are_bundled": True,
        "total_size_bytes": total,
        "total_size_gib": round(total / (1024 ** 3), 3),
        "models": [
            {
                "id": "qwen35",
                "name": "Qwen3.5-2B Q4_K_M",
                "role": "master_brain",
                "license": "Apache-2.0",
                "model_asset": "qwen35/" + QWEN_FILE,
                "native_context_from_model_card": 262144,
                "app_context_profile": 2048,
                "language_note": "Qwen3.5 is the primary multilingual text model; app-level context is deliberately bounded for this 6 GB Android target.",
                "runtime_status": "BUNDLED_TEXT_RUNTIME_LOADABLE_AFTER_EXTRACTION_AND_DEVICE_BENCHMARK",
                "source": f"https://huggingface.co/{QWEN_REPO}/tree/{QWEN_REV}",
            },
            {
                "id": "lfm3_omni",
                "name": "LFM3-Omni-2B Q4_K_M",
                "role": "multimodal_specialist",
                "license": "LFM Open License v1.0",
                "model_asset": "lfm3-omni/" + LFM_FILE,
                "projector_asset": "lfm3-omni/" + LFM_MMPROJ_FILE,
                "native_context_from_model_card": 32768,
                "text_languages": ["en", "ar", "zh", "fr", "de", "it", "ja", "ko", "pt", "es", "vi", "th", "id", "hi", "ru", "pl"],
                "speech_locales": ["ar", "da", "de", "el", "en-GB", "en-US", "fi", "fr", "he", "it", "ja", "ko", "nl", "pl", "pt", "es", "sv", "tr", "zh"],
                "bengali_support": "Not listed in the published text or speech language list; use Qwen for Bengali-first interaction.",
                "modalities": ["text", "image", "audio_input", "speech_output", "video_with_soundtrack"],
                "runtime_status": "MODEL_AND_PROJECTOR_BUNDLED_MTMD_ANDROID_ADAPTER_REQUIRED_BEFORE_OMNI_FEATURES_ARE_MARKED_READY",
                "source": f"https://huggingface.co/{LFM_REPO}/tree/{LFM_REV}",
            },
        ],
        "files": entries,
        "redistribution_notice": "The LFM Open License v1.0 permits redistribution subject to its terms, including a $10,000,000 annual-revenue threshold for commercial use. Recipients must receive the licence. Preserve both licence files.",
    }
    (asset_root / "asset-manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Bundled and verified {len(entries)} model/licence files ({total:,} bytes / {total / (1024 ** 3):.3f} GiB) into {asset_root}")


if __name__ == "__main__":
    main()
