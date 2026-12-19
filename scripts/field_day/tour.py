"""Generate the Open Yard tour for each supported datapack."""

import json
from pathlib import Path


def install(pack: Path, *, legacy, create):
    functions = pack / "data/fieldday/function"
    functions.mkdir(parents=True, exist_ok=True)
    commands = []
    add = commands.append

    def write(name, lines):
        (functions / f"{name}.mcfunction").write_text("\n".join(lines) + "\n", encoding="utf-8")

    def block(x, y, z, state):
        add(f"setblock {x} {y} {z} minecraft:{state}")

    def label(x, y, z, facing, lines):
        messages = ",".join(json.dumps(json.dumps(line) if legacy else line) for line in lines)
        block(x, y, z, f"dark_oak_wall_sign[facing={facing}]"
              f'{{front_text:{{messages:[{messages}],has_glowing_text:1b,color:"white"}},is_waxed:1b}}')

    def post(x, y, z, facing, color, lines, command):
        dx, dz = {"east": (1, 0), "west": (-1, 0), "south": (0, 1)}[facing]
        block(x, y, z, f'command_block{{Command:"{command}",TrackOutput:0b}}')
        block(x, y + 1, z, color + "_concrete")
        block(x, y + 2, z, "dark_oak_slab")
        label(x + dx, y + 1, z + dz, facing, lines)
        block(x + dx, y, z + dz, f"stone_button[face=wall,facing={facing}]")

    def stock(x, y, z, slot, *items):
        for index, item in enumerate(items, slot):
            add(f"item replace block {x} {y} {z} container.{index} with {item}")

    # Open gaps between posts and keep the original north path through the center.
    add("fill -8 63 -12 8 63 2 minecraft:smooth_stone")
    add("fill -1 63 -12 0 63 2 minecraft:spruce_planks")
    for x, color in ((-6, "lime"), (6, "light_blue")):
        add(f"fill {x} 63 -10 {x} 63 2 minecraft:{color}_concrete")
        for z in (-11, 1):
            block(x, 63, z, "sea_lantern")

    write("sunshine", ["time set day", "weather clear"])
    block(-4, 64, 3, "stripped_spruce_log")
    label(-4, 64, 4, "south", ["TOUR HUB", "Walk north", "Press buttons", "HOME returns"])
    if create != "none":
        yard = "Crank + copper" if create == "native" else "Wheel + cargo"
        post(-7, 64, 4, "south", "orange", ["CREATE YARD", yard, "Train east", "v  PRESS  v"],
             "tp @p[distance=..6] -39.5 64 34.5 180 10")
        post(-10, 64, 4, "south", "orange", ["TRAIN", "Kennel Depot", "Conductor kit", "v  PRESS  v"],
             "tp @p[distance=..6] -19.5 64 39.5 180 10")
    post(5, 64, 4, "south", "light_blue", ["RAIN", "Rain / clear", "Toggle", "v  PRESS  v"],
         "function fieldday:toggle_rain")
    post(8, 64, 4, "south", "light_blue", ["THUNDER", "Two minutes", "Rain to clear", "v  PRESS  v"],
         "weather thunder 120s")
    # Arrive on the ground with the activity ahead. Select the visitor at the button.
    stops = [
        (-8, 2, "KENNEL", "Tame Biscuit", "Bone + bed", "-17.5 64 -3.5 180 10"),
        (-8, -1, "AGILITY", "Baton + food", "Run east", "-1.5 64 -29.5 180 12"),
        (-8, -4, "PASTURE", "Herd + dig", "Chop logs", "-36.5 64 4.5 90 10"),
        (-8, -7, "SNOW", "Snowball", "Coat + plow", "snow"),
        (-8, -10, "NETHER", "Walk through", "the portal", "-20.5 64 9.5 180 5"),
        (8, 2, "FETCH", "Ball + bubbles", "Throw east", "13.5 64 -8.5 180 12"),
        (8, -1, "POND", "Boat + swim", "Dive for ball", "43.5 64 -3.5 180 12"),
        (8, -4, "PACKS", "Wear + dye", "Wash here", "18.5 64 16.5 180 10"),
        (8, -7, "BEDS + POST", "Night + day", "Mailbox", "27.5 64 17.5 180 10"),
        (8, -10, "FLIGHT + END", "Deck or End", "Two buttons", "37.5 64 8.5 180 10"),
        (-5, -12, "VILLAGE", "Find a second", "Frenchie", "village"),
        (-2, -12, "DARK MINE", "Call your dog", "Mine east", "-44.5 56 -20.5 -90 8"),
        (2, -12, "OUTPOST", "Long distance", "Delivery", "138.5 64 24.5 180 10"),
        (5, -12, "RESET", "Daylight", "Clear skies", "sunshine"),
    ]
    for x, z, title, line2, line3, destination in stops:
        facing, color = ("south", "orange") if z == -12 else (
            ("east", "lime") if x < 0 else ("west", "light_blue"))
        action = "tp @s " + destination if " " in destination else "function fieldday:" + destination
        post(x, 64, z, facing, color, [title, line2, line3, "v  PRESS  v"],
             "execute as @p[distance=..6] run " + action)

    # Keep the stair mouth open at x=-45..-44, z=-15. The solid shell prevents
    # water and skylight leaks. Recess the ores into the wall, leaving a clear lane.
    add("fill -55 53 -26 -15 62 -15 minecraft:stone")
    add("fill -54 56 -23 -17 60 -17 minecraft:air")
    add("fill -45 56 -16 -44 59 -15 minecraft:air")
    add("fill -54 55 -23 -17 55 -17 minecraft:polished_andesite")
    for x in (-49, -39, -32, -24, -18):
        for z in (-23, -17):
            add(f"fill {x} 56 {z} {x} 59 {z} minecraft:stripped_spruce_log")
        add(f"fill {x} 60 -23 {x} 60 -17 minecraft:stripped_spruce_log[axis=z]")
    for x, ore in ((-37, "coal"), (-34, "iron"), (-30, "copper"), (-27, "gold"),
                   (-25, "diamond"), (-21, "lapis")):
        add(f"fill {x - 1} 56 -24 {x} 57 -24 minecraft:{ore}_ore")
    # A dim landmark at each end leaves the middle below hard-hat light thresholds.
    for x in (-47, -18):
        block(x, 60, -20, "polished_andesite")
        block(x, 59, -20, "soul_lantern[hanging=true]")
    block(-43, 56, -19, "barrel[facing=up]")
    stock(-43, 56, -19, 0, "diamond_pickaxe", "frenchies:frenchie_whistle", "torch 16",
          "water_bucket", "golden_apple 4", "bread 16")
    block(-43, 57, -19, "dark_oak_planks")
    label(-43, 57, -20, "north",
          ["MINE EAST", "Call dog here", "Wait 2 sec", "No torches"])

    # Existing garden, village, outpost and dimension exits already lead home.
    returns = [
        (-12, 64, -6), (3, 64, -32), (36, 64, -32), (-36, 64, 2),
        (-17, 64, 7), (11, 64, -11), (46, 64, -6), (16, 64, 12),
        (33, 64, 11), (42, 64, 5), (35, 86, 5), (-40, 56, -23), (-19, 56, -23),
    ]
    if create != "none":
        returns.extend([(-37, 64, 31), (-12, 64, 40), (-12, 64, 56)])
    for x, y, z in returns:
        post(x, y, z, "south", "yellow", ["HOME", "Trailhead", "Call your dog", "v  PRESS  v"],
             "execute as @p[distance=..6] run function fieldday:home")

    ball, bubbles = "frenchies:squeaky_toy", "frenchies:bubble_toy"
    stock(-15, 64, -6, 9, "beef 16", "cooked_chicken 16", "water_bucket", "frenchies:frenchie_whistle")
    stock(-2, 64, -32, 9, "beef 16", "cooked_chicken 16", "oak_boat", "frenchies:frenchie_whistle")
    stock(13, 64, -11, 9, ball, bubbles, bubbles, "slime_spawn_egg 4")
    stock(43, 64, -6, 9, ball, bubbles, "oak_boat", "lead 4")
    stock(27, 64, 11, 9, "frenchies:dog_bed", "frenchies:frenchie_whistle", "frenchies:mailbox")
    block(-51, 64, -32, "barrel[facing=up]")
    stock(-51, 64, -32, 0, ball, bubbles, "snowball 16", "frenchies:frenchie_whistle")
    for x, z, lines in [
        (-4, -32, ["OFFHAND", "Hold beef", "Use baton", "on dog"]),
        (12, -11, ["SQUEAK", "Tap or hold", "then release", "Empty hand"]),
        (44, -6, ["BOAT", "Dog follows", "Board first", "Check bow"]),
        (-52, -32, ["SNOW FETCH", "Throw ball", "on thin snow", "Watch dive"]),
        (-14, -6, ["DOG BED", "Use whistle", "on bed then", "dismiss dog"]),
    ]:
        block(x, 64, z, "stripped_spruce_log")
        label(x, 64, z + 1, "south", lines)
    write("tour", commands)
