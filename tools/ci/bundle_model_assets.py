#!/usr/bin/env python3
"""Create lightweight model metadata only; large GGUF weights are owner-downloaded.

Qwen3.5-2B is downloaded on demand by the app after an explicit owner action.
LFM3-Omni is intentionally not shipped until its Android multimodal bridge,
device budget and license suitability are separately approved and validated.
"""
from __future__ import annotations

import argparse
import json
import shutil
from pathlib import Path

QWEN_REPO = "SoAIHQ/Qwen3.5-2B-GGUF"
QWEN_REV = "377fa65bb36aa83414de1ab3b40f6f15b0324cdc"
QWEN_FILE = "Qwen3.5-2B-Q4_K_M.gguf"
QWEN_SHA256 = "a8b50de00b780c0f3c16f07cb041a1ecd678b6e22fd8cde91e57fe4b5031523b"


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--app-module", required=True, type=Path)
    args = parser.parse_args()
    app_module = args.app_module.resolve()
    if not (app_module / "build.gradle.kts").is_file():
        raise SystemExit(f"Android app module not found: {app_module}")

    asset_root = app_module / "src" / "main" / "assets" / "models"
    if asset_root.exists():
        shutil.rmtree(asset_root)
    asset_root.mkdir(parents=True, exist_ok=True)
    manifest = {
        "schema_version": 3,
        "assets_are_bundled": False,
        "total_size_bytes": 0,
        "models": [
            {
                "id": "qwen35",
                "name": "Qwen3.5-2B Q4_K_M",
                "role": "master_brain",
                "license": "Apache-2.0",
                "model_asset": QWEN_FILE,
                "download_url": f"https://huggingface.co/{QWEN_REPO}/resolve/{QWEN_REV}/{QWEN_FILE}",
                "source_repo": QWEN_REPO,
                "source_revision": QWEN_REV,
                "sha256": QWEN_SHA256,
                "native_context_from_model_card": 262144,
                "app_context_profile": 2048,
                "runtime_status": "OWNER_DOWNLOAD_REQUIRED_DEVICE_BENCHMARK_REQUIRED",
                "language_note": "Qwen3.5 is the selected multilingual text Master Brain. The app keeps a conservative mobile context profile.",
            }
        ],
        "files": [],
        "notice": "This APK contains model metadata, not large model weights. Qwen3.5 is downloaded only after the owner taps the download action; partial downloads are resumable and the final SHA-256 is verified. LFM3-Omni is not included in this lean build.",
    }
    (asset_root / "asset-manifest.json").write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print("Created lean Qwen model metadata; no GGUF weights were embedded in the APK.")


if __name__ == "__main__":
    main()
