"""Synthetic archive checks. No game, network or installed evidence directory needed."""
import hashlib
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

import multiplayer_evidence as evidence


CHECKOUT = Path(__file__).resolve().parents[1]
GUARD = "Minecraft playtest: mouse capture blocked, window hidden (SDL)"


class MultiplayerEvidenceTest(unittest.TestCase):
    def setUp(self):
        build = CHECKOUT / "build"
        build.mkdir(exist_ok=True)
        temporary = TemporaryDirectory(dir=build)
        self.addCleanup(temporary.cleanup)
        self.base = Path(temporary.name)
        self.root = self.base / "disposable"
        self.root.mkdir()
        self.archive = self.base / "archive" / ("a" * 32)

    def write(self, name, value):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(value, encoding="utf-8")

    def start(self, scenario="swim"):
        evidence.begin(self.archive, CHECKOUT, scenario, "26.3")
        self.assertEqual(self.manifest()["status"], "INCOMPLETE")
        self.write("prepare.log", "BUILD SUCCESSFUL\n")
        self.write("Server/world/level.dat", "do-not-copy")
        self.write("Owner/options.txt", "do-not-copy")
        self.write("launch/RunVmArgs.txt", "do-not-copy")

    def phase(self, n, result="PASS"):
        self.write(f"ready-{n}", "ready")
        self.write(f"phase-{n}.result", result)
        for role in evidence.ROLES:
            self.write(f"{role}-{n}.log", "Stopping!\nError: --accessToken do-not-copy\n")
            self.write(f"{role}-{n}.err", GUARD if role != "Server" else "")

    def swim(self):
        self.phase(1)
        for name, value in (("Owner/surface", "captain"), ("Owner/dive", "scuba"),
                            ("Visitor/first", "tick=1 scuba dive=1 level"),
                            ("Visitor/blend", "tick=20, blended=true"),
                            ("Visitor/resurfaced", "tick=28, outfit=CAPTAIN")):
            self.write(name, value)

    def manifest(self):
        return json.loads((self.archive / "manifest.json").read_text(encoding="utf-8"))

    def finish(self, stage, expected):
        result = evidence.finish(self.archive, self.root, stage)
        self.root.rename(self.base / "moved")
        receipt = self.manifest()
        self.assertEqual(result, expected)
        self.assertEqual(receipt["status"], expected)
        self.assertEqual(receipt["stage"], stage)
        self.assertEqual(receipt["runId"], self.archive.name)
        self.assertRegex(receipt["revision"], r"^[0-9a-f]{40}$")
        self.assertIsInstance(receipt["dirty"], bool)
        self.assertEqual(bool(receipt["changesSha256"]), receipt["dirty"])
        for path in self.archive.rglob("*"):
            if path.is_file():
                self.assertNotIn(b"do-not-copy", path.read_bytes())
        for name, record in receipt["logs"].items():
            self.assertEqual(hashlib.sha256((self.archive / name).read_bytes()).hexdigest(), record["diagnosticsSha256"])
        return receipt

    def test_swim_pass(self):
        self.start()
        self.swim()
        digest = hashlib.sha256((self.root / "Owner-1.log").read_bytes()).hexdigest()
        saved = self.finish("complete", "PASS")
        self.assertEqual(saved["logs"]["Owner-1.log"]["sha256"], digest)
        self.assertEqual(saved["phases"][0]["guards"], {"Owner": [GUARD], "Visitor": [GUARD]})
        self.assertEqual((self.archive / "Visitor/first").read_text(), "tick=1 scuba dive=1 level")
        self.assertEqual((self.archive / "Owner-1.log").read_text(), "Stopping!\n")

    def test_failed_phase_preserves_reason_despite_missing_markers(self):
        self.start()
        self.phase(1, "FAIL RISE: tilted diver")
        self.write("Visitor/failure", "tilted diver")
        saved = self.finish("result", "FAIL")
        self.assertEqual((self.archive / "phase-1.result").read_text(), "FAIL RISE: tilted diver")
        self.assertEqual(saved["markers"]["Visitor/failure"], "tilted diver")
        self.assertEqual(saved["phases"][0]["result"], "FAIL")

    def test_pass_without_guard_or_blend_is_incomplete(self):
        self.start()
        self.swim()
        self.write("Visitor-1.err", "Minecraft playtest: mouse capture blocked, window visible (SDL)")
        (self.root / "Visitor/blend").unlink()
        missing = self.finish("complete", "INCOMPLETE")["missing"]
        self.assertIn("Visitor-1 hidden window guard", missing)
        self.assertIn("Visitor/blend", missing)

    def test_prepare_failure(self):
        self.start()
        self.write("prepare.log", "BUILD FAILED\n")
        self.finish("prepare", "INCOMPLETE")
        self.assertEqual((self.archive / "prepare.log").read_text(), "BUILD FAILED\n")

    def test_start_failure(self):
        self.start()
        self.write("Server-1.log", "java.lang.IllegalStateException: missing server\n")
        saved = self.finish("start", "INCOMPLETE")
        self.assertIn("Server-1.log", saved["logs"])

    def test_timeout_even_with_pass_file(self):
        self.start()
        self.swim()
        self.finish("timeout", "INCOMPLETE")

    def test_missing_second_phase(self):
        self.start("legacy")
        self.phase(1)
        self.assertIn("phase-2.result", self.finish("run", "INCOMPLETE")["missing"])

    def test_restart_without_swim_markers(self):
        self.start("playful")
        self.phase(1)
        self.phase(2)
        self.assertEqual(len(self.finish("complete", "PASS")["phases"]), 2)

    def test_delivery_without_swim_markers(self):
        self.start("delivery")
        self.phase(1)
        self.finish("complete", "PASS")


if __name__ == "__main__":
    unittest.main()
