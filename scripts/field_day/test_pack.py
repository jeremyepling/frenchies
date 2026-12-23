"""Check the generated Field Day packs without launching a game or server."""
from itertools import combinations
import json
from pathlib import Path
import re
from tempfile import TemporaryDirectory
import unittest

if __package__:
    from .build_world import configure
    from .legacy_pack import prepare
else:
    from build_world import configure
    from legacy_pack import prepare


class FieldDayPackTest(unittest.TestCase):
    def generate(self, **options):
        with TemporaryDirectory() as directory:
            pack = Path(directory)
            prepare(pack, **options)
            data = pack / "data/fieldday"
            self.metadata = json.loads((pack / "pack.mcmeta").read_text(encoding="utf8"))["pack"]
            self.functions = {file.stem: file.read_text(encoding="utf8") for file in data.glob("function/*.mcfunction")}
            self.commands = "\n".join(self.functions.values())
            self.tables = [json.loads(file.read_text(encoding="utf8")) for file in data.glob("loot_table/*.json")]
            self.weather = json.loads((data / "predicate/raining.json").read_text(encoding="utf8"))
            for name in re.findall(r"function fieldday:([a-z_]+)", self.commands):
                self.assertIn(name, self.functions)

    def test_pack_formats_and_stations_without_create(self):
        for version, expected in (("1.21.1", 48), ("26.1.2", [101, 1]), ("26.3", [121, 0]),
                                  ("26.4.1", [129, 0])):
            with self.subTest(minecraft=version):
                self.generate(minecraft=version, create="none")
                legacy = version == "1.21.1"
                if legacy:
                    self.assertEqual(self.metadata["pack_format"], expected)
                else:
                    self.assertEqual(self.metadata["min_format"], expected)
                    self.assertEqual(self.metadata["max_format"], expected)
                modern = version not in ("1.21.1", "26.1.2")
                self.assertEqual(self.weather, {"type" if modern else "condition": "minecraft:weather_check",
                                                "raining": True})
                for table in self.tables:
                    entry = table["pools"][0]["entries"][0]
                    self.assertEqual(entry["name"], "minecraft:filled_map" if modern else "minecraft:map")
                    modifiers = entry["modifier" if modern else "functions"]
                    self.assertEqual(modifiers[0]["type" if modern else "function"], "minecraft:exploration_map")
                    tag = "minecraft:village" if legacy else "minecraft:on_plains_village_maps"
                    self.assertEqual(modifiers[0]["destination"], "#" + tag if modern else tag)
                self.assertEqual(len(self.tables), 2)
                self.assertIn("gamerule spawnRadius 0" if legacy else "gamerule minecraft:respawn_radius 0",
                              self.commands)
                for title, function in (("TOUR HUB", "tour"), ("DISPATCH", "construct"), ("OPEN YARD", "construct")):
                    text = json.dumps(json.dumps(title) if legacy else title)
                    self.assertIn("messages:[" + text, self.functions[function])
                self.assertIn("setblock -14 64 -10 frenchies:toy_basket", self.commands)
                self.assertIn("item replace block -13 64 -7 container.0 with frenchies:bubble_toy", self.commands)
                self.assertIn("item replace block -15 64 -6 container.2 with frenchies:dog_bed", self.commands)
                self.assertIn("Watch the nose", self.commands)
                self.assertIn("Front paws only", self.functions["construct"])
                self.assertIn("Scuba + 4 paws", self.functions["construct"])
                self.assertIn("container.2 with frenchies:mailbox", self.commands)
                self.assertIn("minecraft:bundle_contents", self.commands)
                self.assertNotRegex(self.commands, "OWNER_UUID|BOX_UUID|create:|exercise_wheel|Workshop|"
                                    "CREATE YARD|TRAIN|Kennel Depot|Stockpile|Pond Halt")
                for position in ("-7 64 5", "-10 64 5", "-37 64 31", "-12 64 40", "-12 64 56"):
                    self.assertNotIn(f"setblock {position} ", self.functions["tour"])

    def test_native_create(self):
        self.generate(providers=("farmersdelight", "sophisticatedbackpacks", "waystones"))
        for token in ("create:hand_crank", "Wheel + cargo", "Crouch + wrench", "create:shaft",
                      "frenchies:exercise_wheel[facing=west]", "create:wrench", "TargetTrack:[I;-2,0,0]",
                      "From:[-0.5d,0d,-1.5d]", "create:train_schedule", "Depot Loop"):
            self.assertIn(token, self.commands)

    def test_optional_supplies(self):
        mods = ("farmersdelight", "sophisticatedbackpacks", "waystones")
        for count in range(len(mods) + 1):
            for installed in combinations(mods, count):
                with self.subTest(providers=installed):
                    self.generate(minecraft="26.3", create="none", providers=installed)
                    for mod in mods:
                        self.assertEqual(mod + ":" in self.commands, mod in installed)
                    for treat in ("homemade_dog_biscuit", "chicken_training_treat", "hearty_dog_stew"):
                        self.assertEqual("frenchies:" + treat in self.commands, "farmersdelight" in installed)

    def test_world_rejects_unsupported_stations(self):
        for version, loader, create, providers in (
                ("1.21.1", "fabric", "native", []), ("26.3", "neoforge", "adapted", []),
                ("26.4.1", "neoforge", "none", ["sophisticatedbackpacks"])):
            with self.assertRaises(ValueError):
                configure(dict(minecraft=version, loader=loader, create=create, providers=providers), None)

    def test_world_checks_follow_provider_presence(self):
        for mode, providers in (("none", []), ("native", ["waystones", "sophisticatedbackpacks", "farmersdelight"])):
            recipe = dict(minecraft="1.21.1", loader="neoforge", create=mode, providers=providers)
            configure(recipe, None)
            checks = recipe["checks"]
            self.assertIn("50 58 -14 minecraft:water", checks["swim-pond"])
            self.assertEqual("rail-yard" in checks, mode == "native")
            for mod in ("waystones", "sophisticatedbackpacks", "farmersdelight"):
                self.assertEqual(mod in checks, mod in providers)
            if mode == "native":
                self.assertIn("frenchies:exercise_wheel", checks["rail-yard"])
                self.assertIn("create:wrench", checks["rail-yard"])

    def test_unsupported_targets(self):
        for version, mode in (("1.21.1", "adapted"), ("26.3", "native"), ("26.3", "adapted"), ("26.1.2", "adapted"), ("26.4", "adapted"),
                              ("26.4.1", "adapted"), ("26.1.2", "unknown"), ("1.21", "none")):
            with self.subTest(minecraft=version, create=mode), self.assertRaises(ValueError):
                self.generate(minecraft=version, create=mode)


if __name__ == "__main__":
    unittest.main()
