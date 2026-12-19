import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

import provider_matrix as matrix


class ProviderTests(unittest.TestCase):
    def test_every_pin_has_an_assertion(self):
        for key, target in matrix.TARGETS.items():
            expected = matrix.expectations(target)
            self.assertIn("frenchies:companion_waystones", expected)
            self.assertEqual("frenchies:create_exercise_wheel" in expected, key == "1.21.1-neoforge")
            self.assertEqual("frenchies:sophisticated_backpack_menu" in expected,
                             key in ("1.21.1-neoforge", "26.1.2-neoforge", "26.3-neoforge"))
            self.assertTrue(any(case.startswith("frenchies:frenchie_frontpack_") for case in expected))

    def test_client_requires_actual_provider_step(self):
        plan = matrix.client("1.21.1", "fabric", "frontpack", ["trinkets"], set())
        self.assertEqual(plan, dict(markers=["trinkets"], flags=["-PwithTrinkets=true"]))
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "renamed.jar"
            with ZipFile(path, "w") as jar:
                jar.writestr("META-INF/neoforge.mods.toml", '[[mods]]\nmodId="curios"')
            installed = matrix.jar_ids(path, "neoforge")
            plan = matrix.client("26.3", "neoforge", "frontpack", [], installed)
            self.assertEqual(plan, dict(markers=["curios"], flags=[]))

    def test_unsupported_requests(self):
        with self.assertRaises(ValueError):
            matrix.client("26.4.1", "neoforge", "backpack", [], set())
        with self.assertRaises(ValueError):
            matrix.client("1.21.1", "neoforge", "kitchen", [], set())
        with self.assertRaises(ValueError):
            matrix.client("26.3", "fabric", "frontpack", ["curios"], set())

    def test_wrong_or_skipped_test_cannot_pass(self):
        with tempfile.TemporaryDirectory() as tmp:
            report = Path(tmp) / "gametest.xml"
            for body in ("", "<skipped/>", "<error/>", "<failure/>"):
                report.write_text(f'<testsuite><testcase name="actual">{body}</testcase></testsuite>')
                with self.assertRaises(ValueError):
                    matrix.verify(report, {"actual" if body else "missing"})
