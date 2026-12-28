# SPDX-License-Identifier: GPL-3.0-only
"""Generate update.json for the APK and release notes uploaded with this release."""
import argparse
import hashlib
import json
import re
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument("apk", type=Path)
parser.add_argument("metadata", type=Path, help="Gradle output-metadata.json for the APK")
args = parser.parse_args()
meta = json.loads(args.metadata.read_text(encoding="utf-8"))
entry, = meta["elements"]
version = re.fullmatch(r"(\d+\.\d+\.\d+)-phone\.(\d+)", entry["versionName"])
if not version or meta["applicationId"] != "com.x.hongguotv.review":
    parser.error("Expected a HongGuoGo phone build")
base, build = version.groups()
tag = f"phone-v{base}-{build}"
body = Path(__file__).with_name(f"phone.{build}.md").read_text(encoding="utf-8")
if f"`{meta['applicationId']}`" not in body or f"versionCode 为 `{entry['versionCode']}`" not in body:
    parser.error("Release notes do not match the build")
data = args.apk.read_bytes()
if data != (args.metadata.parent / entry["outputFile"]).read_bytes():
    parser.error("APK differs from the build output")
release = {
    "tag_name": tag, "draft": False, "prerelease": False, "body": body,
    "assets": [{
        "name": "Go.apk", "state": "uploaded", "size": len(data),
        "digest": "sha256:" + hashlib.sha256(data).hexdigest(),
        "browser_download_url": f"https://github.com/TazevuJek17/HongGuoTV/releases/download/{tag}/Go.apk",
    }],
}
args.apk.with_name("update.json").write_text(
    json.dumps(release, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
)
