#!/usr/bin/env python3
"""Read-only preflight for Horivya alpha releases. Existing assets are never rebuilt."""
from __future__ import annotations

import argparse
import json
import os
from pathlib import Path
import re
import sys
import urllib.error
import urllib.request

REPO = "KoalaSan/Horivya."
DIGEST = re.compile(r"sha256:[0-9a-f]{64}")
VERSION = re.compile(r"([0-9]{1,9})\.([0-9]{1,9})\.[0-9]{1,9}")


def parse_version(text: str) -> tuple[str, int, str]:
    props = {}
    for line in text.splitlines():
        if line.strip() and not line.startswith("#"):
            key, value = line.split("=", 1)
            if key in props:
                raise ValueError("Duplicate version property")
            props[key] = value.strip()
    name = props.get("versionName", "")
    match = VERSION.fullmatch(name)
    raw_code = props.get("versionCode", "")
    if not match or not re.fullmatch(r"[1-9][0-9]{0,9}", raw_code):
        raise ValueError("Invalid version metadata")
    code = int(raw_code)
    tag = props.get("releaseTag", "")
    if code > 2_100_000_000 or tag != f"v{match[1]}.{match[2]}.{code}-alpha":
        raise ValueError("Alpha releaseTag must encode versionCode and major/minor")
    return name, code, tag


def evaluate_release(name: str, tag: str, release: dict | None) -> str:
    if release is None:
        return "new"
    if (
        release.get("tag_name") != tag
        or release.get("name") != f"Horivya {name}"
        or release.get("draft") is not False
        or release.get("prerelease") is not True
    ):
        raise ValueError("Existing tag is not the expected complete alpha release; refuse to rebuild")
    assets = release.get("assets")
    if not isinstance(assets, list):
        raise ValueError("Existing tag has missing assets; refuse to rebuild")
    expected = [f"Horivya-v{name}.apk", f"Horivya-v{name}.apk.sha256"]
    asset_by_name = {}
    for asset in assets:
        if not isinstance(asset, dict):
            raise ValueError("Invalid release asset")
        asset_name = asset.get("name")
        if asset_name in expected:
            if asset_name in asset_by_name:
                raise ValueError("Duplicate release asset")
            asset_by_name[asset_name] = asset
    for asset_name in expected:
        asset = asset_by_name.get(asset_name, {})
        digest = asset.get("digest")
        size = asset.get("size")
        if (
            asset.get("state") != "uploaded"
            or type(size) is not int or size <= 0
            or not isinstance(digest, str) or not DIGEST.fullmatch(digest)
            or asset.get("browser_download_url") != f"https://github.com/{REPO}/releases/download/{tag}/{asset_name}"
        ):
            raise ValueError(f"Existing alpha asset {asset_name} is incomplete or invalid; refuse to rebuild")
    return "published"


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def fetch_release(tag: str, repo: str, token: str) -> dict | None:
    if repo != REPO or not token:
        raise ValueError("Expected repository and read-only GitHub token")
    request = urllib.request.Request(
        f"https://api.github.com/repos/{REPO}/releases/tags/{tag}",
        headers={
            "Accept": "application/vnd.github+json",
            "Authorization": f"Bearer {token}",
            "X-GitHub-Api-Version": "2022-11-28",
            "User-Agent": "Horivya-alpha-preflight",
        },
    )
    try:
        with urllib.request.build_opener(NoRedirect()).open(request, timeout=30) as response:
            result = json.load(response)
            if not isinstance(result, dict):
                raise ValueError("Invalid GitHub release response")
            return result
    except urllib.error.HTTPError as error:
        if error.code == 404:
            return None
        raise RuntimeError(f"GitHub release lookup failed with HTTP {error.code}; refuse to rebuild") from None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--version-file", required=True, type=Path)
    parser.add_argument("--repository", required=True)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    name, code, tag = parse_version(args.version_file.read_text())
    release = fetch_release(tag, args.repository, os.environ.get("GH_TOKEN", ""))
    status = evaluate_release(name, tag, release)
    with args.output.open("a") as out:
        print(f"status={status}", file=out)
    print(f"{tag}: {status}; " + (
        "verified existing published assets, skip signing and build" if status == "published" else "new release may build"
    ))


if __name__ == "__main__":
    try:
        main()
    except (ValueError, RuntimeError, OSError) as exc:
        print(str(exc), file=sys.stderr)
        sys.exit(1)
