"""Prepare code-native models and copy the author's local PNGs; textures stay outside Git."""
import argparse
import copy
import json
import re
import shutil
import struct
import gzip
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/zombierool_classic"
DATA = ROOT / "src/main/resources/data"


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def reserved_png(size, color=(255,255,255,255), height=None):
    def chunk(kind, data):
        return struct.pack(">I",len(data))+kind+data+struct.pack(">I",zlib.crc32(kind+data)&0xffffffff)
    height = size if height is None else height
    pixels=(b"\x00"+bytes(color)*size)*height
    return b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",size,height,8,6,0,0,0))+chunk(b"IDAT",zlib.compress(pixels))+chunk(b"IEND",b"")


def model(name, parent, textures):
    write(ASSETS / f"models/block/{name}.json", {"parent": parent, "textures": textures})


def item(name, texture=None):
    write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": texture or f"zombierool_classic:item/{name}"}})


def loot(name):
    write(DATA / f"zombierool_classic/loot_tables/blocks/{name}.json", {
        "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"zombierool_classic:{name}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def block_item(name, parent=None):
    write(ASSETS / f"models/item/{name}.json", {"parent": f"zombierool_classic:block/{parent or name}"})
    loot(name)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--guns", type=Path)
    parser.add_argument("--zombierool", type=Path)
    parser.add_argument("--minecraft", type=Path)
    parser.add_argument("--sounds",type=Path)
    parser.add_argument("--classic",type=Path,default=Path.home()/"Desktop/Classic")
    args = parser.parse_args()
    archive=args.classic/"AmmoBar_ResourcePack_1.20.1.zip"
    if archive.exists():
        with zipfile.ZipFile(archive) as pack:
            for name in ("font/bar.json","textures/font/bullets.png","textures/font/grenades.png","textures/font/rockets.png"):
                key="assets/ammo/"+name
                if key in pack.namelist():
                    target=ROOT/"src/main/resources/assets/ammo"/name;target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(pack.read(key))
    elif (args.classic/"ammo/font/bar.json").exists():
        write(ROOT/"src/main/resources/assets/ammo/font/bar.json",json.loads((args.classic/"ammo/font/bar.json").read_text()))
        for source in (args.classic/"ammo/textures/font").glob("*.png"):
            target=ROOT/"src/main/resources/assets/ammo/textures/font"/source.name;target.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(source,target)
    barricade_source=args.classic/"Barricaded door"
    if barricade_source.exists():
        for source in barricade_source.glob("*.png"):
            target=ASSETS/"textures/block"/source.name;target.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(source,target)
    variants={}
    for stage in range(6):
        for half in ("lower","upper"):
            name=f"barricaded_door_{stage}_{half}"
            texture="zombierool_classic:block/lower_door" if half=="lower" else f"zombierool_classic:block/barricade{stage}"
            elements=[]
            if stage or half=="lower":
                # Dedicated lower panel; stage sprites occupy the upper block in full.
                uv=[0,0,16,16]
                elements=[{"from":[0,0,7],"to":[16,16,9],"faces":{face:{"texture":"#all","uv":uv} for face in ("north","south","east","west","up","down")}}]
            write(ASSETS/f"models/block/{name}.json",{"textures":{"all":texture,"particle":"minecraft:block/oak_planks"},"elements":elements,"render_type":"minecraft:cutout"})
            mirrored=copy.deepcopy(elements)
            for element in mirrored:
                for face in element["faces"].values():
                    u0,v0,u1,v1=face["uv"];face["uv"]=[u1,v0,u0,v1]
            write(ASSETS/f"models/block/{name}_right.json",{"textures":{"all":texture,"particle":"minecraft:block/oak_planks"},"elements":mirrored,"render_type":"minecraft:cutout"})
            for facing,angle in {"north":0,"east":90,"south":180,"west":270}.items():
                for hinge in ("left","right"):
                    variants[f"facing={facing},half={half},hinge={hinge},stage={stage}"]={"model":f"zombierool_classic:block/{name}"+("_right" if hinge=="right" else ""),"y":angle}
    write(ASSETS/"blockstates/barricaded_door.json",{"variants":variants})
    item("barricaded_door","zombierool_classic:block/lower_door")
    write(ASSETS/"blockstates/broken_door.json",{"variants":{"":{"model":"zombierool_classic:block/broken_door"}}})
    write(ASSETS/"models/block/broken_door.json",{"textures":{"particle":"minecraft:block/oak_planks"},"elements":[]})
    guns = ["pistol", "assault_rifle", "heavy_rifle", "light_rifle", "sniper_rifle", "rocket_launcher", "grenade", "battle_rifle", "bolt_action_rifle", "service_rifle", "bullpup_rifle", "magnum", "raygun"]
    for name in guns:
        item(name)
        source=(args.guns/f"{name}.png") if args.guns and (args.guns/f"{name}.png").exists() else args.classic/f"{name}.png"
        if source.exists():
            raw = source.read_bytes()
            if struct.unpack(">II", raw[16:24]) != (16, 16):
                raise ValueError(f"{source}: expected exactly 16x16")
            target = ASSETS / f"textures/item/{name}.png"
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, target)
    item("smg","zombierool_classic:item/light_rifle")
    item("lmg","zombierool_classic:item/heavy_rifle")
    sounds=args.sounds or (args.guns.parent/"sons" if args.guns else args.classic/"sons")
    events={}
    for name in ("buy","explosion_old","gun_fire_upgraded","start_zombie","zombie_soundtrack","next_wave_zombie"):
        events[name]={"sounds":[{"name":f"zombierool_classic:{name}","stream":name=="zombie_soundtrack"}]}
        if sounds and (sounds/f"{name}.ogg").is_file():
            target=ASSETS/f"sounds/{name}.ogg";target.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(sounds/f"{name}.ogg",target)
    write(ASSETS/"sounds.json",events)
    next_wave=ASSETS/"sounds/next_wave_zombie.ogg"
    if next_wave.exists():
        raw=next_wave.read_bytes();identity=raw.index(b"\x01vorbis");rate=struct.unpack_from("<I",raw,identity+12)[0]
        pages=[m.start() for m in re.finditer(b"OggS",raw)]
        samples=max(struct.unpack_from("<q",raw,page+6)[0] for page in pages)
        write(DATA/"zombierool_classic/wave_timing.json",{"next_wave_ticks":(samples*20+rate-1)//rate+2})
    item("texture_kit", "minecraft:item/painting")
    item("custom_gun", "minecraft:item/iron_horse_armor")
    gun_model = json.loads((ASSETS / "models/item/custom_gun.json").read_text())
    gun_model["overrides"] = [{"predicate": {"custom_model_data": i}, "model": f"zombierool_classic:item/pack_{i}"} for i in range(1, 65)]
    write(ASSETS / "models/item/custom_gun.json", gun_model)
    for i in range(1, 65):
        item(f"pack_{i}")
        target=ASSETS/f"textures/item/pack_{i}.png";target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(reserved_png(16))
    for name, texture in {"player_spawner": "gold_block", "zombie_spawner": "mossy_cobblestone", "spider_spawner": "black_wool",
                          "restrict": "red_stained_glass", "buyable_obstacle": "bricks", "buyable_weapon": "target_top"}.items():
        model(name, "minecraft:block/cube_all", {"all": f"zombierool_classic:block/{name}" if name in ("player_spawner","zombie_spawner","spider_spawner","restrict") else f"minecraft:block/{texture}"})
        write(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"zombierool_classic:block/{name}"}}})
        block_item(name)
    for i in range(32):
        base = f"texture_{i}"
        tex = f"zombierool_classic:block/{base}"
        # The packaged fallback references vanilla white wool; the live world pack overrides it.
        texture_map = {"all": tex}
        model(base, "minecraft:block/cube_all", texture_map)
        write(ASSETS / f"blockstates/{base}.json", {"variants": {f"facing={d}": {"model": f"zombierool_classic:block/{base}","y":a} for d,a in {"north":0,"east":90,"south":180,"west":270}.items()}})
        block_item(base)
        for suffix, parent, mapping in [("stairs", "stairs", {"bottom": tex, "top": tex, "side": tex}),
                                         ("stairs_inner", "inner_stairs", {"bottom": tex, "top": tex, "side": tex}),
                                         ("stairs_outer", "outer_stairs", {"bottom": tex, "top": tex, "side": tex}),
                                         ("slab", "slab", {"bottom": tex, "top": tex, "side": tex}),
                                         ("slab_top", "slab_top", {"bottom": tex, "top": tex, "side": tex}),
                                         ("fence_post", "fence_post", {"texture": tex}), ("fence_side", "fence_side", {"texture": tex}),
                                         ("fence_inventory", "fence_inventory", {"texture": tex}),
                                         ("wall_post", "template_wall_post", {"wall": tex}), ("wall_side", "template_wall_side", {"wall": tex}),
                                         ("wall_tall", "template_wall_side_tall", {"wall": tex}), ("wall_inventory", "wall_inventory", {"wall": tex}),
                                         ("pane_post", "template_glass_pane_post", {"pane": tex, "edge": tex}),
                                         ("pane_side", "template_glass_pane_side", {"pane": tex, "edge": tex}),
                                         ("pane_side_alt", "template_glass_pane_side_alt", {"pane": tex, "edge": tex}),
                                         ("pane_noside", "template_glass_pane_noside", {"pane": tex, "edge": tex}),
                                         ("pane_noside_alt", "template_glass_pane_noside_alt", {"pane": tex, "edge": tex})]:
            model(f"{base}_{suffix}", f"minecraft:block/{parent}", mapping)
        variants = {}
        for direction, angle in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
            for half in ("bottom", "top"):
                for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                    parent = "stairs" + ("_inner" if shape.startswith("inner") else "_outer" if shape.startswith("outer") else "")
                    y = angle + (-90 if shape.endswith("left") else 0) + (90 if half == "top" and shape != "straight" else 0)
                    variants[f"facing={direction},half={half},shape={shape}"] = {"model": f"zombierool_classic:block/{base}_{parent}", "x": 180 if half == "top" else 0, "y": y % 360, "uvlock": True}
        write(ASSETS / f"blockstates/{base}_stairs.json", {"variants": variants})
        write(ASSETS / f"blockstates/{base}_slab.json", {"variants": {f"type={state}": {"model": f"zombierool_classic:block/{base}{suffix}"} for state, suffix in [("bottom", "_slab"), ("top", "_slab_top"), ("double", "")]}})
        fence = [{"apply": {"model": f"zombierool_classic:block/{base}_fence_post"}}]
        wall = [{"when": {"up": "true"}, "apply": {"model": f"zombierool_classic:block/{base}_wall_post"}}]
        pane = [{"apply": {"model": f"zombierool_classic:block/{base}_pane_post"}}]
        for direction, angle in {"north": 0, "east": 90, "south": 180, "west": 270}.items():
            fence.append({"when": {direction: "true"}, "apply": {"model": f"zombierool_classic:block/{base}_fence_side", "y": angle, "uvlock": True}})
            for height in ("low", "tall"):
                wall.append({"when": {direction: height}, "apply": {"model": f"zombierool_classic:block/{base}_wall_{'side' if height == 'low' else 'tall'}", "y": angle, "uvlock": True}})
            pane.append({"when": {direction: "true"}, "apply": {"model": f"zombierool_classic:block/{base}_pane_side", "y": angle}})
        for shape, multipart in [("fence", fence), ("wall", wall), ("pane", pane)]:
            write(ASSETS / f"blockstates/{base}_{shape}.json", {"multipart": multipart})
        for shape in ("stairs", "slab", "fence", "wall", "pane"):
            block_item(f"{base}_{shape}", f"{base}_{shape}_inventory" if shape in ("fence", "wall") else base if shape == "pane" else None)
        head = {"textures":{"all":tex},"elements":[{"from":[4,0,4],"to":[12,8,12],"faces":{face:{"texture":"#all"} for face in ("up","down","north","south","east","west")}}]}
        write(ASSETS / f"models/block/{base}_head.json",head)
        write(ASSETS / f"blockstates/{base}_head.json",{"variants":{f"facing={d}":{"model":f"zombierool_classic:block/{base}_head","y":a} for d,a in {"north":0,"east":90,"south":180,"west":270}.items()}})
        block_item(f"{base}_head")
        item(f"{base}_item",tex)
        item(f"{base}_bucket","minecraft:item/water_bucket")
        door={}
        for half in ("lower","upper"):
            for hinge in ("left","right"):
                for opened in (False,True):
                    name=f"{base}_door_{'bottom' if half=='lower' else 'top'}_{hinge}{'_open' if opened else ''}"
                    parent=f"minecraft:block/door_{'bottom' if half=='lower' else 'top'}_{hinge}{'_open' if opened else ''}"
                    model(name,parent,{"top":tex+"_door_top","bottom":tex+"_door_bottom"})
                    for facing,angle in {"east":0,"south":90,"west":180,"north":270}.items():
                        door[f"facing={facing},half={half},hinge={hinge},open={str(opened).lower()}"]={"model":f"zombierool_classic:block/{name}","y":angle}
        write(ASSETS / f"blockstates/{base}_door.json",{"variants":door})
        item(f"{base}_door",tex+"_door_item")
        loot(f"{base}_head")
        write(ASSETS / f"blockstates/{base}_water.json",{"variants":{"":{"model":f"zombierool_classic:block/{base}_water"}}})
        write(ASSETS / f"models/block/{base}_water.json",{"textures":{"particle":tex}})
    write(DATA / "minecraft/tags/fluids/water.json",{"replace":False,"values":[f"zombierool_classic:texture_{i}{suffix}" for i in range(32) for suffix in ("","_flowing")]})
    write(DATA / "minecraft/tags/blocks/wooden_doors.json",{"replace":False,"values":[f"zombierool_classic:texture_{i}_door" for i in range(32)]})
    for i in range(32):
        path=ASSETS/f"textures/block/texture_{i}.png"
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_bytes(reserved_png(64))
        for suffix in ("bottom", "top", "item"):
            (path.parent/f"texture_{i}_door_{suffix}.png").write_bytes(reserved_png(64,height=128 if suffix=="item" else 64))
    for tag, shape in [("fences", "fence"), ("wooden_fences", "fence"), ("walls", "wall"), ("slabs", "slab"), ("stairs", "stairs")]:
        write(DATA / f"minecraft/tags/blocks/{tag}.json", {"replace": False, "values": [f"zombierool_classic:texture_{i}_{shape}" for i in range(32)]})
    en = {f"item.zombierool_classic.{g}": g.replace("_", " ").title() for g in guns}
    en.update({"key.zombierool_classic.catalog": "Classic creative catalogue", "key.zombierool_classic.reload": "Reload", "key.zombierool_classic.menu": "Classic menu", "key.categories.zombierool_classic": "ZombieRool Classic", "item.zombierool_classic.texture_kit": "Texture Kit"})
    for shape in ("", "_stairs", "_slab", "_fence", "_wall", "_pane", "_door", "_head"):
        en.update({f"block.zombierool_classic.texture_{i}{shape}": f"Texture {i + 1}{shape.replace('_', ' ')}" for i in range(32)})
    for i in range(32):
        en[f"item.zombierool_classic.texture_{i}_item"]=f"Texture {i+1} item"
        en[f"item.zombierool_classic.texture_{i}_bucket"]=f"Texture {i+1} water bucket"
    for name in ("player_spawner", "zombie_spawner", "spider_spawner", "restrict", "buyable_weapon", "buyable_obstacle"):
        en[f"block.zombierool_classic.{name}"] = name.replace("_", " ").title()
    saved_en=ASSETS/"lang/en_us.json"
    if saved_en.exists():en.update(json.loads(saved_en.read_text(encoding="utf-8")))
    write(saved_en,en)
    fr = dict(en)
    fr.update({"key.zombierool_classic.catalog": "Catalogue creatif Classic", "key.zombierool_classic.reload": "Recharger", "key.zombierool_classic.menu": "Menu Classic", "item.zombierool_classic.texture_kit": "Kit de textures"})
    saved_fr=ASSETS/"lang/fr_fr.json"
    if saved_fr.exists():fr.update(json.loads(saved_fr.read_text(encoding="utf-8")))
    write(saved_fr,fr)
    for locale in ("fr_fr","en_us"):
        path=ASSETS/f"lang/{locale}.json";values=json.loads(path.read_text(encoding="utf-8"));values.update({"key.zombierool_classic.interact":"Interagir / réparer" if locale=="fr_fr" else "Interact / rebuild","key.zombierool_classic.grenade":"Lancer une grenade" if locale=="fr_fr" else "Throw grenade","block.zombierool_classic.barricaded_door":"Barricaded Door"});write(path,values)
    listing=[f"zombierool_classic:{g}" for g in guns]+[f"zombierool_classic:{b}" for b in ("texture_kit","player_spawner","zombie_spawner","spider_spawner","restrict","buyable_weapon","buyable_obstacle","barricaded_door")]
    listing += [f"zombierool_classic:texture_{i}{suffix}" for i in range(32) for suffix in ("","_stairs","_slab","_fence","_wall","_pane","_door","_head","_bucket","_item")]
    write(ASSETS/"creative_tab_listing.json",[{"id":"zombierool_classic:classic","name":{"text":"ZombieRool Classic"},"icon":"legacy:icon/tools","listing":listing}])
    def named(tag,name,data):
        raw=name.encode();return bytes([tag])+struct.pack(">H",len(raw))+raw+data
    empty=named(10,"",named(3,"DataVersion",struct.pack(">i",3465))+named(9,"size",b"\x03"+struct.pack(">iiii",3,3,3,3))+named(9,"palette",b"\x0a"+struct.pack(">i",1)+named(8,"Name",struct.pack(">H",13)+b"minecraft:air")+b"\0")+named(9,"blocks",b"\x0a"+struct.pack(">i",0))+named(9,"entities",b"\x0a"+struct.pack(">i",0))+b"\0")
    template=DATA/"zombierool_classic/structures/empty.nbt"
    template.parent.mkdir(parents=True,exist_ok=True)
    template.write_bytes(gzip.compress(empty,mtime=0))
    if args.zombierool:
        source = args.zombierool / "resources/assets/zombierool/textures/block/deco"
        target = ASSETS / "presets/zombierool"
        target.mkdir(parents=True, exist_ok=True)
        names = []
        for png in sorted(source.glob("*.png")):
            if not re.fullmatch(r"[a-zA-Z0-9_-]+\.png", png.name):
                continue
            width, height = struct.unpack(">II", png.read_bytes()[16:24])
            if width in (16, 32, 64) and height % width == 0 and height <= width * 64:
                shutil.copy2(png, target / png.name)
                names.append(png.name)
        write(ASSETS / "presets/zombierool/index.json", names)
        print(f"Prepared {len(names)} ZombieRool preset textures")
    print("Prepared Classic models, languages and local sprites")


if __name__ == "__main__":
    main()
