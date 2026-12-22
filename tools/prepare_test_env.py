"""
Prepare a pre-configured singleplayer test world (LaychenTest) for any module in D:\spawner.
Copies the closest clean vanilla world save (never modifies existing New World saves)
and installs a version-matched `laychen_test` datapack containing:
  - Crafting table, anvil, and stocked supply chest
  - Player hotbar preloaded with Empty Bottles + recipe ingredients + lead/nametag/saddle/emerald
  - 3 fenced pens: (1) Cow "Bessie", Pig, Sheep, Chicken; (2) Librarian Villager with trade; (3) Tamed saddled Horse
  - Buttons to switch Survival/Creative and reset the arena
"""
import argparse
import json
import os
import shutil
import sys

SPAWNER_ROOT = r"D:\spawner"

# Base clean worlds (no gametest mods) mapped by MC version
BASE_WORLDS = {
    "1.20.1":  os.path.join(SPAWNER_ROOT, "forge-1.20.1", "run", "saves", "New World"),
    "1.21.1":  os.path.join(SPAWNER_ROOT, "fabric-1.21.1", "run", "saves", "New World"),
    "1.21.4":  os.path.join(SPAWNER_ROOT, "fabric-1.21.1", "run", "saves", "New World"),
    "1.21.7":  os.path.join(SPAWNER_ROOT, "fabric-1.21.1", "run", "saves", "New World"),
    "1.21.8":  os.path.join(SPAWNER_ROOT, "fabric-1.21.1", "run", "saves", "New World"),
    "1.21.11": os.path.join(SPAWNER_ROOT, "fabric-1.21.1", "run", "saves", "New World"),
    "26.1":    os.path.join(SPAWNER_ROOT, "fabric-26.1", "run", "saves", "New World"),
    "26.2":    os.path.join(SPAWNER_ROOT, "fabric-26.1", "run", "saves", "New World"),
    "26.3":    os.path.join(SPAWNER_ROOT, "fabric-26.3", "run", "saves", "New World"),
    "26.4":    os.path.join(SPAWNER_ROOT, "fabric-26.3", "run", "saves", "New World"),
    "26.4.1":  os.path.join(SPAWNER_ROOT, "fabric-26.3", "run", "saves", "New World"),
}

# Exact data pack format from each MC version's version.json
DATA_PACK_FORMATS = {
    "1.20.1":  {"pack_format": 15},
    "1.21.1":  {"pack_format": 48},
    "1.21.4":  {"pack_format": 61},
    "1.21.7":  {"pack_format": 81},
    "1.21.8":  {"pack_format": 81},
    "1.21.11": {"min_format": [94, 1], "max_format": [94, 1]},
    "26.1":    {"min_format": [101, 1], "max_format": [101, 1]},
    "26.2":    {"min_format": [107, 1], "max_format": [107, 1]},
    "26.3":    {"min_format": [121, 0], "max_format": [121, 0]},
    "26.4":    {"min_format": [129, 0], "max_format": [129, 0]},
    "26.4.1":  {"min_format": [129, 0], "max_format": [129, 0]},
}


def parse_module(module_name: str):
    parts = module_name.split("-", 1)
    if len(parts) != 2:
        raise ValueError(f"Invalid module name: {module_name}")
    return parts[0], parts[1]


def ver_tuple(mc_ver: str):
    return tuple(int(x) for x in mc_ver.split("."))


def build_pack_mcmeta(mc_ver: str) -> str:
    fmt = dict(DATA_PACK_FORMATS[mc_ver])
    fmt["description"] = "Laychen's Lie Client Test Arena"
    return json.dumps({"pack": fmt}, indent=2) + "\n"


def build_functions(mc_ver: str, loader: str):
    vt = ver_tuple(mc_ver)
    is_120 = vt < (1, 21)
    is_modern_nbt = vt >= (1, 21, 5)     # 1.21.5+ equipment.saddle & plain SNBT CustomName
    is_new_rules = vt >= (1, 21, 11)     # 1.21.11+ snake_case GameRules
    count_key = 'Count:1b' if is_120 else 'count:1'

    if is_modern_nbt:
        cow_nbt = '{Tags:["laychen_mob"],CustomName:"Bessie",CustomNameVisible:1b,Health:6.0f,PersistenceRequired:1b}'
        horse_nbt = '{Tags:["laychen_mob"],Tame:1b,PersistenceRequired:1b,equipment:{saddle:{id:"minecraft:saddle",count:1}}}'
    else:
        cow_nbt = '{Tags:["laychen_mob"],CustomName:\'{"text":"Bessie"}\',CustomNameVisible:1b,Health:6.0f,PersistenceRequired:1b}'
        horse_nbt = f'{{Tags:["laychen_mob"],Tame:1b,PersistenceRequired:1b,SaddleItem:{{id:"minecraft:saddle",{count_key}}}}}'

    villager_nbt = (
        '{Tags:["laychen_mob"],PersistenceRequired:1b,'
        'VillagerData:{profession:"minecraft:librarian",level:2,type:"minecraft:plains"},'
        f'Offers:{{Recipes:[{{buy:{{id:"minecraft:emerald",{count_key}}},'
        f'sell:{{id:"minecraft:book",{count_key}}},maxUses:99}}]}}}}'
    )

    if is_new_rules:
        gamerules = [
            "gamerule advance_time false",
            "gamerule advance_weather false",
            "gamerule spawn_mobs false",
        ]
    else:
        gamerules = [
            "gamerule doDaylightCycle false",
            "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false",
        ]

    # Arena coordinates are stored relative to a marker / anchor or fixed at (0, 64, 0)
    # Using execute at @p on first join ensures platform is right under the player regardless of terrain height.
    # Marker stores the arena origin so `reset` always rebuilds in the exact same spot!
    setup_lines = [
        "# Initialize arena once at player position",
        "scoreboard players set #done laychen_test 1",
        *gamerules,
        "time set 6000",
        "weather clear",
        "difficulty peaceful",
        # Spawn anchor marker at player feet
        "execute at @p run kill @e[tag=laychen_anchor]",
        "execute at @p run summon minecraft:marker ~ ~ ~ {Tags:[\"laychen_anchor\"]}",
        "execute at @p run function laychen_test:build_arena",
        "execute at @p run tp @p ~0.5 ~ ~-3.5 0 12",
        "function laychen_test:give_items",
        "gamemode survival @p",
        f'tellraw @p [{{"text":"[Laychen\'s Lie Test] ","color":"gold","bold":true}},{{"text":"{loader} {mc_ver} ","color":"yellow"}},{{"text":"環境已就緒！","color":"green"}}]',
        'tellraw @p {"text":"1) 工作台合成: 4玻璃 + 1按鈕 + 1鑽石 | 2) 右鍵牛(Bessie/HP6)確認Tooltip與染色","color":"gray"}',
        'tellraw @p {"text":"3) 右鍵村民確認擋住交易 | 4) 右鍵馬確認擋住騎乘 | 5) 按鈕可切創造/重置","color":"gray"}',
    ]

    build_arena_lines = [
        "# Relative to laychen_anchor (0,0,0)",
        "fill ~-7 ~-1 ~-6 ~7 ~-1 ~8 minecraft:smooth_quartz",
        "fill ~-7 ~ ~-6 ~7 ~6 ~8 minecraft:air",
        # Light corners
        "setblock ~-6 ~-1 ~-5 minecraft:sea_lantern",
        "setblock ~6 ~-1 ~-5 minecraft:sea_lantern",
        "setblock ~-6 ~-1 ~7 minecraft:sea_lantern",
        "setblock ~6 ~-1 ~7 minecraft:sea_lantern",
        # Crafting station (right in front of player)
        "setblock ~-1 ~ ~0 minecraft:crafting_table",
        "setblock ~-2 ~ ~0 minecraft:anvil",
        "setblock ~1 ~ ~0 minecraft:chest",
        # Stock chest with recipe ingredients & test items
        "item replace block ~1 ~ ~0 container.0 with minecraft:glass 16",
        "item replace block ~1 ~ ~0 container.1 with minecraft:oak_button 4",
        "item replace block ~1 ~ ~0 container.2 with minecraft:stone_button 4",
        "item replace block ~1 ~ ~0 container.3 with minecraft:diamond 8",
        "item replace block ~1 ~ ~0 container.4 with laychenslie:empty_laychens_lie 8",
        "item replace block ~1 ~ ~0 container.5 with minecraft:lead 4",
        "item replace block ~1 ~ ~0 container.6 with minecraft:name_tag 4",
        "item replace block ~1 ~ ~0 container.7 with minecraft:saddle 2",
        "item replace block ~1 ~ ~0 container.8 with minecraft:emerald 16",
        # Utility command blocks (Survival/Creative toggle & Reset)
        'setblock ~-4 ~-1 ~0 minecraft:command_block{Command:"gamemode creative @p"}',
        "setblock ~-4 ~ ~0 minecraft:stone_button[face=floor]",
        'setblock ~-5 ~-1 ~0 minecraft:command_block{Command:"gamemode survival @p"}',
        "setblock ~-5 ~ ~0 minecraft:oak_button[face=floor]",
        'setblock ~4 ~-1 ~0 minecraft:command_block{Command:"function laychen_test:reset"}',
        "setblock ~4 ~ ~0 minecraft:polished_blackstone_button[face=floor]",
        # 3 Fenced Pens (z = 2..6)
        # Outer fences
        "fill ~-5 ~ ~2 ~5 ~ ~6 minecraft:oak_fence",
        # Clear interiors
        "fill ~-4 ~ ~3 ~-2 ~ ~5 minecraft:air",
        "fill ~-1 ~ ~3 ~1 ~ ~5 minecraft:air",
        "fill ~2 ~ ~3 ~4 ~ ~5 minecraft:air",
        # Pen dividers stay solid oak_fence at x=-1/-2? Fix exact dividers:
        "fill ~-5 ~ ~2 ~5 ~ ~2 minecraft:oak_fence",
        "fill ~-5 ~ ~6 ~5 ~ ~6 minecraft:oak_fence",
        "fill ~-5 ~ ~2 ~-5 ~ ~6 minecraft:oak_fence",
        "fill ~-1 ~ ~2 ~-1 ~ ~6 minecraft:oak_fence",
        "fill ~2 ~ ~2 ~2 ~ ~6 minecraft:oak_fence",
        "fill ~5 ~ ~2 ~5 ~ ~6 minecraft:oak_fence",
        # Re-clear interiors precisely
        "fill ~-4 ~ ~3 ~-2 ~ ~5 minecraft:air",
        "fill ~0 ~ ~3 ~1 ~ ~5 minecraft:air",
        "fill ~3 ~ ~3 ~4 ~ ~5 minecraft:air",
        # Gate fronts (easy access if needed)
        "setblock ~-3 ~ ~2 minecraft:oak_fence_gate[facing=south]",
        "setblock ~0 ~ ~2 minecraft:oak_fence_gate[facing=south]",
        "setblock ~3 ~ ~2 minecraft:oak_fence_gate[facing=south]",
        # Clear old test entities in arena
        "kill @e[tag=laychen_mob]",
        # Pen 1 (Left): Cow (Bessie, HP 6), Pig, Sheep, Chicken
        f"summon minecraft:cow ~-3.5 ~ ~4.5 {cow_nbt}",
        'summon minecraft:pig ~-2.5 ~ ~3.5 {Tags:["laychen_mob"],PersistenceRequired:1b}',
        'summon minecraft:sheep ~-3.5 ~ ~3.5 {Tags:["laychen_mob"],PersistenceRequired:1b}',
        'summon minecraft:chicken ~-2.5 ~ ~4.5 {Tags:["laychen_mob"],PersistenceRequired:1b}',
        # Pen 2 (Center): Librarian Villager (Emerald -> Book)
        f"summon minecraft:villager ~0.5 ~ ~4.5 {villager_nbt}",
        # Pen 3 (Right): Tamed Saddled Horse
        f"summon minecraft:horse ~3.5 ~ ~4.5 {horse_nbt}",
    ]

    give_items_lines = [
        "item replace entity @p hotbar.0 with laychenslie:empty_laychens_lie 16",
        "item replace entity @p hotbar.1 with minecraft:glass 16",
        "item replace entity @p hotbar.2 with minecraft:oak_button 4",
        "item replace entity @p hotbar.3 with minecraft:diamond 4",
        "item replace entity @p hotbar.4 with minecraft:lead 4",
        "item replace entity @p hotbar.5 with minecraft:name_tag 4",
        "item replace entity @p hotbar.6 with minecraft:saddle 2",
        "item replace entity @p hotbar.7 with minecraft:emerald 16",
    ]

    reset_lines = [
        "execute at @e[tag=laychen_anchor,limit=1] run function laychen_test:build_arena",
        "function laychen_test:give_items",
        'tellraw @p {"text":"[Laychen\'s Lie Test] 已重置測試場地與生物。","color":"aqua"}',
    ]

    load_lines = [
        "scoreboard objectives add laychen_test dummy",
    ]

    tick_lines = [
        "execute if entity @p unless score #done laychen_test matches 1 run scoreboard players add #wait laychen_test 1",
        "execute if entity @p unless score #done laychen_test matches 1 if score #wait laychen_test matches 20.. run function laychen_test:setup",
    ]

    return {
        "load": "\n".join(load_lines) + "\n",
        "tick": "\n".join(tick_lines) + "\n",
        "setup": "\n".join(setup_lines) + "\n",
        "build_arena": "\n".join(build_arena_lines) + "\n",
        "give_items": "\n".join(give_items_lines) + "\n",
        "reset": "\n".join(reset_lines) + "\n",
    }


def write_datapack(world_dir: str, mc_ver: str, loader: str):
    dp_dir = os.path.join(world_dir, "datapacks", "laychen_test")
    if os.path.exists(dp_dir):
        shutil.rmtree(dp_dir)

    func_folder = "functions" if ver_tuple(mc_ver) < (1, 21) else "function"
    ns_func_dir = os.path.join(dp_dir, "data", "laychen_test", func_folder)
    tag_dir = os.path.join(dp_dir, "data", "minecraft", "tags", func_folder)
    os.makedirs(ns_func_dir, exist_ok=True)
    os.makedirs(tag_dir, exist_ok=True)

    with open(os.path.join(dp_dir, "pack.mcmeta"), "w", encoding="utf-8", newline="\n") as f:
        f.write(build_pack_mcmeta(mc_ver))

    funcs = build_functions(mc_ver, loader)
    for name, content in funcs.items():
        with open(os.path.join(ns_func_dir, f"{name}.mcfunction"), "w", encoding="utf-8", newline="\n") as f:
            f.write(content)

    with open(os.path.join(tag_dir, "load.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"values": ["laychen_test:load"]}, f)
    with open(os.path.join(tag_dir, "tick.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"values": ["laychen_test:tick"]}, f)


def ensure_options_txt(run_dir: str):
    opt_path = os.path.join(run_dir, "options.txt")
    desired = {
        "onboardAccessibility": "false",
        "pauseOnLostFocus": "false",
        "skipMultiplayerWarning": "true",
        "tutorialStep": "none",
    }
    os.makedirs(run_dir, exist_ok=True)
    if not os.path.exists(opt_path):
        with open(opt_path, "w", encoding="utf-8", newline="\n") as f:
            for k, v in desired.items():
                f.write(f"{k}:{v}\n")
        return
    with open(opt_path, "r", encoding="utf-8", errors="replace") as f:
        lines = f.read().splitlines()
    seen = set()
    new_lines = []
    for line in lines:
        if ":" in line:
            k = line.split(":", 1)[0]
            if k in desired:
                new_lines.append(f"{k}:{desired[k]}")
                seen.add(k)
                continue
        new_lines.append(line)
    for k, v in desired.items():
        if k not in seen:
            new_lines.append(f"{k}:{v}")
    with open(opt_path, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(new_lines) + "\n")


def prepare_module(module_name: str, world_name: str = "LaychenTest", reset_world: bool = True):
    loader, mc_ver = parse_module(module_name)
    if mc_ver not in BASE_WORLDS:
        raise ValueError(f"Unsupported MC version {mc_ver} for {module_name}")

    base_world = BASE_WORLDS[mc_ver]
    if not os.path.exists(base_world):
        raise FileNotFoundError(f"Base world not found: {base_world}")

    run_dir = os.path.join(SPAWNER_ROOT, module_name, "run")
    saves_dir = os.path.join(run_dir, "saves")
    target_world = os.path.join(saves_dir, world_name)

    os.makedirs(saves_dir, exist_ok=True)
    if reset_world or not os.path.exists(target_world):
        if os.path.exists(target_world):
            shutil.rmtree(target_world)
        shutil.copytree(base_world, target_world)
        lock = os.path.join(target_world, "session.lock")
        if os.path.exists(lock):
            os.remove(lock)

    write_datapack(target_world, mc_ver, loader)
    ensure_options_txt(run_dir)
    print(f"[PREPARE] {module_name}: base={os.path.relpath(base_world, SPAWNER_ROOT)} -> {target_world}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("module", help="Module directory name (e.g. fabric-26.4.1)")
    parser.add_argument("--world", default="LaychenTest")
    parser.add_argument("--no-reset", action="store_true")
    args = parser.parse_args()
    prepare_module(args.module, args.world, reset_world=not args.no_reset)


if __name__ == "__main__":
    main()
