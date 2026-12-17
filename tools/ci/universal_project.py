#!/usr/bin/env python3
"""Prepare and validate the Android project stored in DEADSHOT source archives."""
from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import sys
import zipfile
from pathlib import Path, PurePosixPath

PREFERRED = (
    "DEADSHOT_AI_Integrated_Development_Source.zip",
    "DEADSHOT_AI_First_Personal_Release_Source.zip",
    "DEADSHOT_Premium_UI_Source_Fixed.zip",
    "DEADSHOT_Premium_UI_Source_Initial.zip",
)

def fail(message: str) -> None:
    print(f"::error::{message}", file=sys.stderr)
    raise SystemExit(1)

def is_project(root: Path) -> bool:
    settings = (root / "settings.gradle").is_file() or (root / "settings.gradle.kts").is_file()
    app = (root / "app" / "build.gradle").is_file() or (root / "app" / "build.gradle.kts").is_file()
    return settings and app

def safe_extract(archive: Path, destination: Path) -> None:
    destination.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(archive) as zf:
        for info in zf.infolist():
            name = info.filename.replace("\\", "/")
            member = PurePosixPath(name)
            if member.is_absolute() or ".." in member.parts:
                fail(f"Unsafe path in source archive: {name}")
            target = (destination / Path(*member.parts)).resolve()
            if destination.resolve() not in target.parents and target != destination.resolve():
                fail(f"Archive path escapes extraction directory: {name}")
        zf.extractall(destination)

def find_project(search_root: Path) -> Path | None:
    if is_project(search_root):
        return search_root
    for settings in list(search_root.rglob("settings.gradle")) + list(search_root.rglob("settings.gradle.kts")):
        candidate = settings.parent
        if is_project(candidate):
            return candidate
    return None

def prepare(repo: Path, output: Path) -> None:
    existing = find_project(repo)
    if existing:
        project = existing
    else:
        archives = [repo / name for name in PREFERRED if (repo / name).is_file()]
        if not archives:
            archives = sorted(repo.glob("*.zip"))
        if not archives:
            fail("No Android project found and no source ZIP archive exists in the repository.")
        work = repo / ".ci" / "incoming"
        if work.exists():
            shutil.rmtree(work)
        work.mkdir(parents=True)
        project = None
        tried = []
        for archive in archives:
            extract_dir = work / archive.stem
            try:
                safe_extract(archive, extract_dir)
                candidate = find_project(extract_dir)
                tried.append(f"{archive.name}: {'project found' if candidate else 'no Gradle Android project'}")
                if candidate:
                    project = candidate
                    break
            except (zipfile.BadZipFile, OSError) as exc:
                tried.append(f"{archive.name}: {exc}")
        if project is None:
            fail("Could not locate settings.gradle(.kts) plus app/build.gradle(.kts) in source ZIPs. " + "; ".join(tried))
    # Keep extracted sources in the workspace; do not overwrite the repository's tracked files.
    project = project.resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    with output.open("a", encoding="utf-8") as stream:
        stream.write(f"project_root={project}\n")
    print(f"Android project root: {project}")

def sdk(project: Path, output: Path) -> None:
    gradle_files = [project / "app" / "build.gradle.kts", project / "app" / "build.gradle",
                    project / "build.gradle.kts", project / "build.gradle"]
    text = "\n".join(p.read_text(encoding="utf-8", errors="replace") for p in gradle_files if p.is_file())
    patterns = [
        r"compileSdk(?:Version)?\\s*(?:=|\\()\\s*(?:\\"|')?(\\d+)",
        r"compileSdk\\s+(\\d+)",
    ]
    compile_sdk = None
    for pattern in patterns:
        match = re.search(pattern, text)
        if match:
            compile_sdk = match.group(1)
            break
    if not compile_sdk:
        fail("Could not detect compileSdk from app/build.gradle(.kts). Please declare compileSdk = <API level>.")
    build_tools_match = re.search(r"buildToolsVersion\\s*(?:=)?\\s*[\"']([0-9.]+)[\"']", text)
    build_tools = build_tools_match.group(1) if build_tools_match else ""
    with output.open("a", encoding="utf-8") as stream:
        stream.write(f"compile_sdk={compile_sdk}\n")
        stream.write(f"build_tools={build_tools}\n")
    print(f"Detected compileSdk={compile_sdk}, buildTools={build_tools or 'runner default'}")

def validate(project: Path, repo: Path) -> None:
    if not is_project(project):
        fail(f"Invalid Android project root: {project}")
    if not (project / "app" / "src" / "main" / "AndroidManifest.xml").is_file():
        fail("AndroidManifest.xml is missing from app/src/main/.")
    json_files = []
    for base in (repo, project):
        if base.exists():
            json_files.extend(base.glob("*.json"))
    checked = set()
    for file in json_files:
        if file.resolve() in checked:
            continue
        checked.add(file.resolve())
        try:
            json.loads(file.read_text(encoding="utf-8"))
        except Exception as exc:
            fail(f"Invalid JSON in {file}: {exc}")
    print(f"Android project structure valid; checked {len(checked)} root JSON file(s).")

def main() -> None:
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="command", required=True)
    p = sub.add_parser("prepare")
    p.add_argument("--repo-root", required=True)
    p.add_argument("--github-output", required=True)
    s = sub.add_parser("sdk")
    s.add_argument("--project-root", required=True)
    s.add_argument("--github-output", required=True)
    v = sub.add_parser("validate")
    v.add_argument("--project-root", required=True)
    v.add_argument("--repo-root", default=os.environ.get("GITHUB_WORKSPACE", "."))
    args = parser.parse_args()
    if args.command == "prepare":
        prepare(Path(args.repo_root).resolve(), Path(args.github_output))
    elif args.command == "sdk":
        sdk(Path(args.project_root).resolve(), Path(args.github_output))
    else:
        validate(Path(args.project_root).resolve(), Path(args.repo_root).resolve())

if __name__ == "__main__":
    main()
