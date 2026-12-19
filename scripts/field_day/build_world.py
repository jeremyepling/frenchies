"""Generate a verified Frenchie Field Day save from a configured NeoForge server."""
import argparse
import json
from pathlib import Path
import sys

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
from provider_matrix import require


def configure(recipe, profile):
    if recipe["create"] not in ("none", "native"):
        raise ValueError("Field Day only supports official Create")
    requested = set(recipe["providers"])
    if recipe["create"] == "native":
        requested.add("create")
    require(recipe["minecraft"], recipe["loader"], requested)
    if profile:
        recipe.update({key: profile[key] for key in ("id", "name", "jars", "loaderVersion")})
    else:
        recipe["name"] = "Frenchie Field Day - " + ("Open Yard" if recipe["create"] == "none" else "Create Yard")
    recipe["functions"] = ["fieldday:build", "fieldday:tour"]
    recipe["buildOnly"] = ["build.mcfunction", "construct.mcfunction", "tour.mcfunction"]
    stations = json.loads((HERE / "stations.json").read_text(encoding="utf8"))
    recipe["checks"] = stations["checks"]
    for mod, check in stations["providerChecks"].items():
        if mod in recipe["providers"]:
            recipe["checks"][mod] = check
    if recipe["create"] != "none":
        recipe["checks"]["rail-yard"] = stations["createCheck"]
    if recipe["minecraft"] == "1.21.1":
        recipe["copperName"] = """[minecraft:custom_name='"Yard copper"']"""


def prepare(pack, recipe):
    import legacy_pack
    legacy_pack.prepare(pack, recipe["providers"], minecraft=recipe["minecraft"], create=recipe["create"])


def setup(send, probe, recipe):
    send("forceload add -80 -64 159 144")
    send("execute in minecraft:the_nether run forceload add -16 -16 15 15")
    send("execute in minecraft:the_end run forceload add 80 -16 111 15")
    probe("execute if loaded -56 64 -43 if loaded -45 64 36 if loaded 138 64 25 if loaded 47 64 81"
          " in minecraft:the_nether if loaded -2 64 1"
          " in minecraft:the_end if loaded 97 55 1", "fieldday-loaded")


def verify(send, probe, recipe):
    probe("execute if data storage fieldday:site built", "fieldday-built")
    probe("execute if block 4 64 -36 frenchies:agility_hurdle[facing=east]"
          " if block 32 64 -36 frenchies:agility_tunnel[facing=east]", "agility")
    probe("execute if items block 20 64 15 container.4 minecraft:filled_map", "cache-map")
    probe("execute if block 47 64 81 frenchies:dog_bed", "village-bed")
    for x, z in [(-18, -9), (47, 81)]:
        probe(f"execute if entity @e[type=frenchies:frenchie,x={x},y=64,z={z},distance=..16,"
              f"nbt={{FrenchiePetBed:{{pos:[I;{x},64,{z}]}}}}]", f"dog-{x}")
    probe("execute in minecraft:the_nether if block -2 65 1 minecraft:nether_portal"
          " in minecraft:the_end if block 97 56 1 minecraft:stone_button", "dimensions")
    # The server has no logged-in player. Check power at the real button and
    # command block, then send a marker through the identical home function.
    for dim, x, y, z in [("the_nether", -2, 64, 4), ("the_nether", -2, 64, -2),
                         ("the_end", 97, 55, 1)]:
        origin = f"execute in minecraft:{dim}"
        block = f"{x} {y} {z}"
        button = f"{x} {y + 1} {z}"
        probe(f'{origin} if data block {block} {{Command:"execute as @p[distance=..5] run function fieldday:home"}}'
              f" if block {button} minecraft:stone_button[face=floor]", f"home-wired-{dim}-{z}")
        send(f"{origin} run setblock {button} minecraft:stone_button[face=floor,powered=true]")
        probe(f"{origin} if data block {block} LastExecution", f"home-powered-{dim}-{z}")
        send(f"{origin} run setblock {button} minecraft:stone_button[face=floor,powered=false]")
        send(f'{origin} run summon minecraft:marker {x} {y + 1} {z} {{Tags:["fieldday_probe"]}}')
        send(f"{origin} as @e[type=minecraft:marker,tag=fieldday_probe] at @s run function fieldday:home")
        probe("execute positioned 0.5 64 6.5 if entity @e[type=minecraft:marker,tag=fieldday_probe,distance=..0.05]",
              f"home-landed-{dim}-{z}")
        send("kill @e[type=minecraft:marker,tag=fieldday_probe]")
    if recipe["create"] == "none":
        return
    probe("execute if items block -20 64 35 container.8 create:schedule", "schedule")
    probe("execute if block -42 63 36 minecraft:gold_block"
          " if block -30 64 36 minecraft:barrel[facing=west]"
          " if block -31 64 36 minecraft:air if block -31 65 36 minecraft:air"
          " if block -30 64 44 create:depot if block -17 66 42 create:red_seat"
          " if block -15 64 40 create:track_station if block -15 64 56 create:track_station"
          " if entity @e[type=create:super_glue,x=-17,y=65,z=42,distance=..5]", "workshop-ready")
    send("setblock -45 65 36 minecraft:stone_button[face=floor,powered=true]")
    probe("execute positioned -42 64 36 if entity @e[type=minecraft:item,distance=..5,"
          'nbt={Item:{id:"minecraft:copper_ingot",count:1}}]', "stockpile-dispensed")
    send("setblock -45 65 36 minecraft:stone_button[face=floor,powered=false]")
    send("execute positioned -42 64 36 run kill @e[type=minecraft:item,distance=..5]")
    for slot in range(4):
        send(f'item replace block -45 64 36 container.{slot} with minecraft:copper_ingot'
             + recipe.get("copperName", '[minecraft:custom_name="Yard copper"]') + " 64")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("runtime", type=Path, help="installed NeoForge dedicated-server directory with the provider mods")
    parser.add_argument("output", type=Path, help="new output zip path")
    parser.add_argument("--java", default="java", help="Java 21 for 1.21.1 or Java 25 for 26.1.2")
    parser.add_argument("--recipe", type=Path, help="Field Day world manifest")
    parser.add_argument("--work-dir", type=Path, help="parent directory for the private server copy")
    parser.add_argument("--frenchies-jar", type=Path, help="use this NeoForge Frenchies jar in the private copy")
    parser.add_argument("--tools", type=Path, help="minecraft-workspace workspace/tools/playtest")
    args = parser.parse_args()
    tools = args.tools or next((p / "workspace/tools/playtest" for p in HERE.parents
                                if (p / "workspace/tools/playtest/world_recipe.py").is_file()), None)
    if not tools:
        parser.error("Pass --tools pointing to minecraft-workspace/workspace/tools/playtest")
    sys.path.insert(0, str(tools))
    import field_day
    recipe = json.loads((args.recipe or HERE / "world.json").read_text(encoding="utf8"))
    if recipe["minecraft"] != "1.21.1":
        parser.error("Use a supported Field Day target")
    replacement = ("frenchies-*.jar", args.frenchies_jar) if args.frenchies_jar else None
    field_day.build(args.runtime, args.output, recipe["minecraft"], recipe["loader"],
                    args.java, HERE.parents[1], args.work_dir, replacement, recipe)


if __name__ == "__main__":
    main()
