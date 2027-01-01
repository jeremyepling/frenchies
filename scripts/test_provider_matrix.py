import json
import tempfile
import unittest
from unittest.mock import patch
from pathlib import Path
from zipfile import ZipFile

import provider_matrix as matrix


class ProviderTests(unittest.TestCase):
    def test_every_pin_has_an_assertion(self):
        for key, target in matrix.TARGETS.items():
            expected = matrix.expectations(target)
            self.assertIn("frenchies:companion_waystones", expected)
            self.assertTrue(matrix.LIFECYCLE_CASES <= expected)
            self.assertEqual("frenchies:lifecycle_matrix_create_dig_wheel_pack" in expected,
                             key == "1.21.1-neoforge")
            self.assertEqual("frenchies:create_exercise_wheel" in expected, key == "1.21.1-neoforge")
            self.assertEqual("frenchies:sophisticated_backpack_menu" in expected,
                             key in ("1.21.1-neoforge", "26.1.2-neoforge", "26.3-neoforge"))
            self.assertEqual(any(case.startswith("frenchies:frenchie_frontpack_") for case in expected),
                             target["loader"] == "neoforge" or key == "1.21.1-fabric")
            self.assertEqual("frenchies:frenchie_frontpack_curios_baubles" in expected,
                             key in ("1.21.1-neoforge", "26.1.2-neoforge"))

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

    def test_lifecycle_replay_requires_fresh_matching_report(self):
        key = "1.21.1-neoforge"
        with tempfile.TemporaryDirectory() as tmp, patch.object(matrix, "ROOT", Path(tmp)), \
                patch.object(matrix.subprocess, "run") as gradle:
            report = Path(tmp) / matrix.TARGETS[key]["server_report"].replace("*", "local")
            report.parent.mkdir(parents=True)
            cases = "".join(f'<testcase name="{name}"/>' for name in matrix.LIFECYCLE_CASES)
            shared = f"<testsuite>{cases}</testsuite>"
            report.write_text(shared)
            with self.assertRaisesRegex(ValueError, "fresh report"):
                matrix.run([key], lifecycle=True, providers=False)

            def write_report(command, **kwargs):
                report.write_text(shared)

            gradle.side_effect = write_report
            report.unlink()
            matrix.run([key], lifecycle=True, providers=False, seed=-41, steps=2000)
            args, kwargs = gradle.call_args
            self.assertIn("-PgameTestFilter=frenchies:lifecycle_*", args[0])
            self.assertNotIn("-PproviderSuite=true", args[0])
            self.assertEqual(kwargs["env"]["FRENCHIES_LIFECYCLE_SEED"], "-41")
            self.assertEqual(kwargs["env"]["FRENCHIES_LIFECYCLE_STEPS"], "2000")
            report.unlink()
            with self.assertRaisesRegex(ValueError, "lifecycle_matrix_create_dig_wheel_pack"):
                matrix.run([key], lifecycle=True, providers=True)

    def test_wrong_or_skipped_test_cannot_pass(self):
        with tempfile.TemporaryDirectory() as tmp:
            report = Path(tmp) / "gametest.xml"
            for body in ("", "<skipped/>", "<error/>", "<failure/>"):
                report.write_text(f'<testsuite><testcase name="actual">{body}</testcase></testsuite>')
                with self.assertRaises(ValueError):
                    matrix.verify(report, {"actual" if body else "missing"})
    def test_evidence_records_both_runtime_modes(self):
        target = matrix.TARGETS["26.3-fabric"]
        with tempfile.TemporaryDirectory() as tmp, patch.object(matrix, "ROOT", Path(tmp)), \
                patch.object(matrix.subprocess, "run") as gradle:
            report = Path(tmp) / target["server_report"]
            log = Path(tmp) / next(p for p in target["diagnostics"] if p.endswith("/logs/latest.log"))
            report.parent.mkdir(parents=True)
            log.parent.mkdir(parents=True)

            def write_evidence(command, *, cwd, env, check):
                present = "-PproviderSuite=true" in command
                self.assertIn("--offline", command)
                providers = {name: "test-version" for name, installed in
                             json.loads(env["FRENCHIES_PROVIDER_EXPECTATIONS"]).items() if installed}
                names = matrix.expectations(target) if present else matrix.SHARED_CASES | {
                    "frenchies:dog_treat_registration", "frenchies:frenchie_frontpack_right_click_equip",
                    "frenchies:frenchie_unavailable_death",
                }
                names = names | {"frenchies:provider_runtime"}
                cases = "".join(f'<testcase name="{name}"/>' for name in sorted(names))
                report.write_text(f"<testsuite>{cases}</testsuite>")
                log.write_text(f"Frenchies optional provider runtime: {json.dumps(providers)}\n")

            gradle.side_effect = write_evidence
            evidence = Path(tmp) / "evidence"
            for source in ("classes/java/main", "resources/main"):
                folder = Path(tmp) / "versions" / target["id"] / "build" / source
                folder.mkdir(parents=True)
                (folder / "fixture").write_text("same build")
            matrix.capture(target, evidence, offline=True)
            result = json.loads((evidence / "result.json").read_text())
            self.assertEqual(result["order"], ["absent", "present"])
            self.assertEqual(result["builds"]["absent"], result["builds"]["present"])
            self.assertNotIn("-PproviderSuite=true", gradle.call_args_list[0].args[0])
            self.assertIn("-PproviderSuite=true", gradle.call_args_list[1].args[0])
            self.assertEqual(result["providers"], {"waystones": "test-version"})
            self.assertIn("companion_waystones", result["tests"])
            self.assertNotIn("companion_waystones", result["absentTests"])
            for name in ("adventure_snow", "companion_reaction_quiet", "frenchie_home_recall"):
                self.assertIn(name, result["tests"])
                self.assertIn(name, result["absentTests"])
            self.assertTrue((evidence / "present/gametest.xml").is_file())
            self.assertTrue((evidence / "absent/latest.log").is_file())
