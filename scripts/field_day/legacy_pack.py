"""Build a Minecraft 1.21.1 datapack from Open Yard and its mail/snow extension."""
import json
from pathlib import Path
import re
import shutil


HERE = Path(__file__).parent
RULES = {
    "respawn_radius": "spawnRadius",
    "spawn_mobs": "doMobSpawning",
    "advance_weather": "doWeatherCycle",
    "advance_time": "doDaylightCycle",
    "keep_inventory": "keepInventory",
    "command_block_output": "commandBlockOutput",
}

# These three Frenchies items are registered only alongside Farmer's Delight.
TREATS = ("frenchies:homemade_dog_biscuit", "frenchies:chicken_training_treat", "frenchies:hearty_dog_stew")
OPTIONAL_SIGNS = {
    "farmersdelight": ("TREAT KITCHEN", "Ingredients", "Treats require", "Farmer's Delight"),
    "sophisticatedbackpacks": ("BACKPACK", "Optional mod", "Sophisticated", "Backpacks"),
    "waystones": ("WAYSTONES", "Optional mod", "Use the outpost", "button nearby"),
}


def component(value):
    # 1.21.1 stores the JSON text component inside an SNBT string.
    return json.dumps(json.dumps(value, ensure_ascii=False), ensure_ascii=False)


def convert_text(command):
    command = re.sub(
        r'(CustomName:|\btext:|minecraft:custom_name=|"minecraft:custom_name":)("(?:[^"\\]|\\.)*")',
        lambda match: match[1] + component(json.loads(match[2])), command)
    return re.sub(r'messages:(\[[^\]]*\])',
                  lambda match: "messages:[" + ",".join(map(component, json.loads(match[1]))) + "]",
                  command)


def convert(command, missing):
    if command.startswith("gamerule minecraft:"):
        rule, value = command.removeprefix("gamerule minecraft:").split()
        return f"gamerule {RULES[rule]} {value}"
    if command.startswith("setworldspawn "):
        return command.rsplit(" ", 1)[0]  # yaw only

    for mod in missing:
        if mod + ":" in command or (mod == "farmersdelight" and any(item in command for item in TREATS)):
            return ""
        if mod == "waystones" and '"WAYSTONE A"' in command:
            return ""
        lines = OPTIONAL_SIGNS[mod]
        if f'messages:["{lines[0]}"' in command:
            command = re.sub(r'messages:\[[^\]]*\]', "messages:" + json.dumps(lines), command)

    # Create 6.0.x uses a BlockPos int array and two relative Vec3 lists.
    command = command.replace("TargetTrack:{X:-2,Y:0,Z:0}", "TargetTrack:[I;-2,0,0]")
    command = command.replace("MinX:-0.5d,MinY:0d,MinZ:-1.5d,MaxX:0.5d,MaxY:2d,MaxZ:1.5d",
                              "From:[-0.5d,0d,-1.5d],To:[0.5d,2d,1.5d]")

    # Leave the night button's command block in place. The expanded mine owns its lava.
    command = command.replace("29 64 11 minecraft:spruce_sign", "28 64 10 minecraft:spruce_sign")
    if command == "setblock -52 56 -21 minecraft:lava":
        return ""
    return convert_text(command)


def place_stations():
    # Build in the same loaded chunks as construct, without scheduling a load-time refill.
    source = (HERE / "stations/place_stations.mcfunction").read_text(encoding="utf8")
    for command in source.splitlines():
        if command.startswith("execute if data storage fieldday:site {ticket"):
            break  # the server runner owns all forceload tickets
        if "OWNER_UUID" in command:
            # MailboxBlock.setPlacedBy registers the actual player's address.
            yield "setblock 23 63 8 minecraft:gold_block"
            continue
        command = command.replace('"Take a bundle","Use it on","your Frenchie"',
                                  '"Place mailbox","on gold to east","then send mail"')
        command = command.replace('"Choose your","mailbox. Open","to collect."',
                                  '"Place on gold","Use bundle on","your Frenchie"')
        # This is a fresh build. The snow layer would block the shelter posts with keep.
        yield convert_text(command.removesuffix(" keep"))
        if command.startswith("setblock 4 64 8 minecraft:barrel"):
            yield "item replace block 4 64 8 container.2 with frenchies:mailbox"


def prepare(destination: Path, providers=()):
    """Write the pack to destination. Supply installed optional mods by mod ID."""
    missing = OPTIONAL_SIGNS.keys() - set(providers)
    shutil.copytree(HERE / "pack", destination, dirs_exist_ok=True)
    metadata = {"pack": {"pack_format": 48, "description": "Frenchie Field Day station shortcuts"}}
    (destination / "pack.mcmeta").write_text(json.dumps(metadata) + "\n", encoding="utf8")
    data = destination / "data/fieldday"
    functions = data / "function"
    (data / "predicate").mkdir(exist_ok=True)
    shutil.copyfile(HERE / "stations/raining.json", data / "predicate/raining.json")
    for name in ("snow.mcfunction", "toggle_rain.mcfunction"):
        shutil.copyfile(HERE / "stations" / name, functions / name)
    construct = functions / "construct.mcfunction"
    commands = [convert(line, missing) for line in construct.read_text(encoding="utf8").splitlines()]
    built = commands.index("data modify storage fieldday:site built set value 1b")
    commands[built:built] = place_stations()
    construct.write_text("\n".join(commands) + "\n", encoding="utf8")
