"""Snapshot the development worlds without copying player profiles or world locks.

Usage: python tools/package_worlds.py
Requires nbtlib. Source saves must be closed before taking the snapshot.
"""
import gzip
import io
import re
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

import nbtlib

ROOT = Path(__file__).resolve().parents[1]
SAVES = ROOT / "run/saves"
OUTPUT = ROOT / "local-assets/worlds"
SKIP_DIRS = {"playerdata", "stats", "advancements"}
SKIP_FILES = {"session.lock", "uid.dat"}
PACKAGED_WORLDS = {"zrc_castle", "zrc_classic", "zrc_pizzeria", "zrc_village"}
WORLD_ID = re.compile(r"[a-z0-9_]+")


def snapshot(world, archive):
    level = nbtlib.load(world / "level.dat")
    data = level["Data"]
    player = data.pop("Player", None)
    settings = nbtlib.load(world / "data/zombierool_classic.dat")["data"]
    markers = settings.get("player", [])
    if not markers:
        raise ValueError(f"No Classic player spawn in {world.name}")
    packed = int(markers[0])

    def signed(value, bits):
        sign_bit = 1 << (bits - 1)
        return (value ^ sign_bit) - sign_bit

    data["SpawnX"] = nbtlib.Int(signed((packed >> 38) & 0x3FFFFFF, 26))
    data["SpawnY"] = nbtlib.Int(signed(packed & 0xFFF, 12) + 1)
    data["SpawnZ"] = nbtlib.Int(signed((packed >> 12) & 0x3FFFFFF, 26))
    data["SpawnAngle"] = nbtlib.Float(player["Rotation"][0] if player and "Rotation" in player else 0)
    data.setdefault("GameRules", nbtlib.Compound())["spawnRadius"] = nbtlib.String("0")
    # Adventure uses the exact spawn instead of searching for a surface above indoor arenas.
    data["GameType"] = nbtlib.Int(2)
    clean_level = io.BytesIO()
    level.write(clean_level)

    with ZipFile(archive, "w", compression=ZIP_DEFLATED) as out:
        out.writestr("level.dat", gzip.compress(clean_level.getvalue(), mtime=0))
        for file in sorted(world.rglob("*")):
            relative = file.relative_to(world)
            if not file.is_file() or file.is_symlink() or any(
                part.startswith(".") or part in SKIP_DIRS for part in relative.parts
            ):
                continue
            if file.name in SKIP_FILES or file.name.startswith("level.dat"):
                continue
            if file.name == "classic_match_journal.dat":
                journal = nbtlib.load(file)
                if not journal["data"].get("active"):
                    continue
                journal["data"]["players"].clear()
                buffer = io.BytesIO()
                journal.write(buffer)
                out.writestr(relative.as_posix(), gzip.compress(buffer.getvalue(), mtime=0))
                continue
            out.write(file, relative.as_posix())


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    ids = []
    for world in sorted(SAVES.iterdir()):
        if world.name not in PACKAGED_WORLDS or not (world / "level.dat").is_file():
            continue
        world_id = re.sub(r"[^a-z0-9]+", "_", world.name.lower()).strip("_")
        if not WORLD_ID.fullmatch(world_id) or world_id in ids:
            raise ValueError(f"Invalid or duplicate world ID: {world.name}")
        target = OUTPUT / f"{world_id}.zip"
        temporary = OUTPUT / f"{world_id}.zip.tmp"
        snapshot(world, temporary)
        temporary.replace(target)
        ids.append(world_id)
        print(f"{world_id}: {target.stat().st_size:,} bytes")
    (OUTPUT / "new_world.zip").unlink(missing_ok=True)
    (OUTPUT / "index.txt").write_text("".join(f"{world_id}\n" for world_id in ids), encoding="ascii")


if __name__ == "__main__":
    main()
