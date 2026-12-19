"""Build a version-specific datapack from Open Yard, the mail/snow stations and tour."""
import json
from pathlib import Path
import re
import shutil

if __package__:
    from . import tour
else:
    import tour


HERE = Path(__file__).parent
# Data pack versions from each Minecraft jar's version.json.
FORMATS = {
    "1.21.1": 48,
    "26.1.2": [101, 1],
    "26.3": [121, 0],
    "26.4": [129, 0],
    "26.4.1": [129, 0],
}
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


def native_create(command):
    # The dog-powered wheel and wrench routes require Create Adapted on 26.x.
    command = command.replace("frenchies:exercise_wheel[facing=west]", "create:hand_crank[facing=west]")
    for title, lines in {
        "EXERCISE WHEEL": ["HAND CRANK", "Hold use", "Watch shaft", "Dog wheel 26.x"],
        "1  STOCKPILE": ["STOCKPILE", "Press button", "Take copper", "to depot"],
        "2  PICKUP": ["GOLD PAD", "Collect drops", "Dog routes", "need 26.x"],
        "3  RECEIVER": ["RECEIVER", "Store copper", "in barrel", "by hand"],
        "4  TEST": ["DROPPER", "One copper", "per press", "Look east"],
        "ALT. RECEIVER": ["CREATE DEPOT", "Use copper", "on top", "Take it back"],
    }.items():
        if f'messages:["{title}"' in command:
            command = re.sub(r'messages:\[[^\]]*\]', "messages:" + json.dumps(lines), command)
    # Create 6.0.x uses a BlockPos int array and two relative Vec3 lists.
    command = command.replace("TargetTrack:{X:-2,Y:0,Z:0}", "TargetTrack:[I;-2,0,0]")
    return command.replace("MinX:-0.5d,MinY:0d,MinZ:-1.5d,MaxX:0.5d,MaxY:2d,MaxZ:1.5d",
                           "From:[-0.5d,0d,-1.5d],To:[0.5d,2d,1.5d]")


def convert(command, missing, legacy):
    if legacy and command.startswith("gamerule minecraft:"):
        rule, value = command.removeprefix("gamerule minecraft:").split()
        return f"gamerule {RULES[rule]} {value}"
    if legacy and command.startswith("setworldspawn "):
        return command.rsplit(" ", 1)[0]  # yaw only

    for mod in missing:
        if mod + ":" in command or (mod == "farmersdelight" and any(item in command for item in TREATS)):
            return ""
        if mod == "waystones" and '"WAYSTONE A"' in command:
            return ""
        lines = OPTIONAL_SIGNS[mod]
        if f'messages:["{lines[0]}"' in command:
            command = re.sub(r'messages:\[[^\]]*\]', "messages:" + json.dumps(lines), command)

    # Leave the night button's command block in place. The expanded mine owns its lava.
    command = command.replace("29 64 11 minecraft:spruce_sign", "28 64 10 minecraft:spruce_sign")
    if command == "setblock -52 56 -21 minecraft:lava":
        return ""
    return convert_text(command) if legacy else command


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
        yield command.removesuffix(" keep")
        if command.startswith("setblock 4 64 8 minecraft:barrel"):
            yield "item replace block 4 64 8 container.2 with frenchies:mailbox"


def prepare_loot(data, minecraft):
    predicate = data / "predicate/raining.json"
    predicate.parent.mkdir(exist_ok=True)
    shutil.copyfile(HERE / "stations/raining.json", predicate)
    if minecraft == "26.1.2":
        return  # Original Open Yard schema.
    if minecraft == "1.21.1":
        # The plains-specific tag exists only inside the experimental trade rebalance.
        for table in (data / "loot_table").glob("*.json"):
            table.write_text(table.read_text(encoding="utf8").replace(
                "minecraft:on_plains_village_maps", "minecraft:village"), encoding="utf8")
        return

    # From 26.3 onwards predicates and item modifiers both dispatch on "type".
    weather = json.loads(predicate.read_text(encoding="utf8"))
    weather["type"] = weather.pop("condition")
    predicate.write_text(json.dumps(weather) + "\n", encoding="utf8")
    for path in (data / "loot_table").glob("*_map.json"):
        table = json.loads(path.read_text(encoding="utf8"))
        entry = table["pools"][0]["entries"][0]
        # exploration_map now attaches data to the supplied item. Frenchies checks FILLED_MAP.
        entry["name"] = "minecraft:filled_map"
        entry["modifier"] = entry.pop("functions")
        for modifier in entry["modifier"]:
            modifier["type"] = modifier.pop("function")
            if modifier["type"] == "minecraft:exploration_map":
                modifier["destination"] = "#" + modifier["destination"]
        path.write_text(json.dumps(table) + "\n", encoding="utf8")


def prepare(destination: Path, providers=(), *, minecraft="1.21.1", create="native"):
    """Write the pack to destination. Supply installed optional mods by mod ID."""
    if minecraft not in FORMATS:
        raise ValueError(f"Unsupported Minecraft version {minecraft}")
    legacy = minecraft == "1.21.1"
    if create != "none" and not (create == "native" and legacy
                                 or create == "adapted" and minecraft in ("26.1.2", "26.3")):
        raise ValueError(f"Unsupported Create mode {create} on Minecraft {minecraft}")
    missing = OPTIONAL_SIGNS.keys() - set(providers)
    shutil.copytree(HERE / "pack", destination, dirs_exist_ok=True)
    version = FORMATS[minecraft]
    formats = {"pack_format": version} if legacy else {"min_format": version, "max_format": version}
    metadata = {"pack": {**formats, "description": "Frenchie Field Day station shortcuts"}}
    (destination / "pack.mcmeta").write_text(json.dumps(metadata) + "\n", encoding="utf8")
    data = destination / "data/fieldday"
    prepare_loot(data, minecraft)
    functions = data / "function"
    for name in ("snow.mcfunction", "toggle_rain.mcfunction"):
        shutil.copyfile(HERE / "stations" / name, functions / name)
    construct = functions / "construct.mcfunction"
    commands = construct.read_text(encoding="utf8").splitlines()
    start = commands.index("# Open Create yard. Keep the dog lane between stockpile and receiver clear")
    end = commands.index("# Kitchen, backpacks and maps by the east field")
    if create == "none":
        del commands[start:end]
        commands.remove("fill -44 63 23 -2 63 24 minecraft:dirt_path")
        commands = [line.replace("SW  Workshop", "W  Pasture") for line in commands]
    elif create == "native":
        commands[start:end] = map(native_create, commands[start:end])
    built = commands.index("data modify storage fieldday:site built set value 1b")
    commands[built:built] = place_stations()
    commands = [convert(line, missing, legacy) for line in commands]
    construct.write_text("\n".join(commands) + "\n", encoding="utf8")
    tour.install(destination, legacy=legacy, create=create)
