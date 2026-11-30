#!/usr/bin/env python3
"""Fetch locally bundled MLBB hero/item icons for the Android APK build.

Source: Ceplin03/database-mlbb.Mobile-Legends-Bang-Bang
Pinned revision: 29f98d037a70a0ce03908562c5be9cab333eedff
"""
import concurrent.futures
import json
import re
import urllib.request
from pathlib import Path

REVISION = "29f98d037a70a0ce03908562c5be9cab333eedff"
RAW = f"https://raw.githubusercontent.com/Ceplin03/database-mlbb.Mobile-Legends-Bang-Bang/{REVISION}"
OUT = Path("app/src/main/res/drawable-nodpi")
OUT.mkdir(parents=True, exist_ok=True)

def slug(value: str) -> str:
    value = value.lower().replace("'", "").replace(".", "")
    value = value.replace("-", " ").replace("&", " and ")
    value = re.sub(r"[^a-z0-9]+", "_", value)
    return value.strip("_")

def get_json(name: str):
    req = urllib.request.Request(f"{RAW}/{name}", headers={"User-Agent": "MLBB-Draft-Companion-AssetBuilder"})
    with urllib.request.urlopen(req, timeout=30) as response:
        return json.loads(response.read().decode("utf-8"))

heroes = get_json("hero.json")
items = get_json("equipment.json")
downloads = []
for hero in heroes:
    filename = hero.get("images-hero")
    name = hero.get("name_hero")
    if filename and name:
        downloads.append((f"images-hero/{filename}", OUT / f"hero_{slug(name)}.png"))
for item in items:
    filename = item.get("logo-equipment")
    name = item.get("name-equipment")
    if filename and name:
        downloads.append((f"logo-equipment/{filename}", OUT / f"item_{slug(name)}.png"))

def fetch(entry):
    source, target = entry
    if target.exists() and target.stat().st_size > 0:
        return True, target.name
    request = urllib.request.Request(f"{RAW}/{source}", headers={"User-Agent": "MLBB-Draft-Companion-AssetBuilder"})
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            data = response.read()
        if not data.startswith(b"\x89PNG"):
            return False, f"{target.name}: response is not PNG"
        target.write_bytes(data)
        return True, target.name
    except Exception as exc:
        return False, f"{target.name}: {exc}"

with concurrent.futures.ThreadPoolExecutor(max_workers=12) as pool:
    results = list(pool.map(fetch, downloads))

success = sum(1 for ok, _ in results if ok)
failures = [message for ok, message in results if not ok]
print(f"MLBB assets: {success}/{len(downloads)} downloaded or cached")
if failures:
    print("\n".join(failures[:20]))
if success < 100:
    raise SystemExit("Too few MLBB icons were downloaded; refusing to build an incomplete APK.")
