"""Resolve the same optional integrations for local clients, Field Day and CI."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tomllib
import xml.etree.ElementTree as ET
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
MATRIX = json.loads((ROOT / "gradle/providers.json").read_text(encoding="utf8"))
TARGETS = {t["id"]: t for t in json.loads((ROOT / ".github/mod-ci.json").read_text())["targets"]}
PROVIDERS = MATRIX["providers"]


def supported(version, loader):
    rows = MATRIX["versions"][MATRIX["aliases"].get(version, version)]
    return {name for name, row in rows.items() if row.get(loader) or row.get("both")}


def require(version, loader, requested):
    missing = set(requested) - supported(version, loader)
    if missing:
        raise ValueError(f"Unsupported on {version} {loader}: {', '.join(sorted(missing))}")


def flags(names):
    return sorted({f"-P{PROVIDERS[name]['flag']}=true" for name in names})


def jar_ids(path, loader):
    with ZipFile(path) as jar:
        if loader == "fabric" and "fabric.mod.json" in jar.namelist():
            return {json.loads(jar.read("fabric.mod.json"))["id"]}
        manifest = "META-INF/neoforge.mods.toml"
        if loader == "neoforge" and manifest in jar.namelist():
            data = tomllib.loads(jar.read(manifest).decode())
            return {m["modId"] for m in data["mods"]}
        return set()


def client(version, loader, scenario, requested, installed):
    accessories = {k for k, spec in PROVIDERS.items() if spec.get("accessory")}
    if set(requested) - accessories:
        raise ValueError("Unknown accessory provider")
    required = {k for k, spec in PROVIDERS.items() if spec.get("client") == scenario}
    if any(version in PROVIDERS[k].get("excludeClient", []) for k in required):
        raise ValueError(f"No {scenario} scenario on {version}")
    markers = set()
    if scenario == "frontpack":
        markers = (installed & accessories) | set(requested)
        required.update(markers)
    require(version, loader, required | (installed & PROVIDERS.keys()))
    return {"flags": flags(required - installed), "markers": sorted(markers)}


# Require each shared transition even when a loader silently drops a registration.
LIFECYCLE_CASES = {
    "frenchies:companion_whistle_unloaded_dismiss",
    "frenchies:lifecycle_seeded",
    "frenchies:lifecycle_matrix_fetch_whistle_sit_thunder",
    "frenchies:lifecycle_matrix_sleep_bubbles_owner_hurt",
    "frenchies:lifecycle_matrix_delivery_lava_rescue",
    "frenchies:lifecycle_matrix_swim_sit_drowning_shore",
    "frenchies:lifecycle_matrix_agility_ball_dimension",
    "frenchies:lifecycle_matrix_agility_ball_catchup",
    "frenchies:lifecycle_matrix_repeated_danger",
}


SHARED_CASES = LIFECYCLE_CASES | {
    "frenchies:adventure_snow",
    "frenchies:companion_reaction_quiet",
    "frenchies:frenchie_home_recall",
}


def expectations(target):
    names = supported(target["minecraft"], target["loader"])
    tests = {"frenchie_unavailable_death", "dog_treat_registration"}
    for name in names:
        tests.update(PROVIDERS[name].get("tests", []))
    return SHARED_CASES | {"frenchies:" + case for case in tests}


def verify(report, expected):
    cases = list(ET.parse(report).iter("testcase"))
    failed = {c.get("name") for c in cases if any(c.find(tag) is not None for tag in ("failure", "error", "skipped"))}
    names = {c.attrib["name"] for c in cases}
    missing = expected - names
    if failed or missing:
        raise ValueError(f"{report}: failed/skipped {sorted(failed)}, missing {sorted(missing)}")
    print(f"{report}: {len(cases)} passed including {len(expected)} required cases", flush=True)
    return names


def capture_mode(target, output, providers, offline):
    output.mkdir()
    known = {name for name in supported(target["minecraft"], target["loader"])
             if providers and not PROVIDERS[name].get("clientOnly")}
    env = os.environ.copy()
    env["FRENCHIES_PROVIDER_EXPECTATIONS"] = json.dumps({
        name: name in known for name in PROVIDERS
    })
    pattern = target["server_report"]
    log_pattern = next(p for p in target["diagnostics"] if p.endswith("/logs/latest.log"))
    previous = {p: p.stat().st_mtime_ns for g in (pattern, log_pattern) for p in ROOT.glob(g)}
    wrapper = [str(ROOT / "gradlew.bat")] if os.name == "nt" else ["bash", "gradlew"]
    flags = ["-PgameTestWaystones=true", "-PproviderSuite=true"] if providers else []
    if offline:
        flags.append("--offline")

    def fresh(glob):
        return [p for p in ROOT.glob(glob) if previous.get(p) != p.stat().st_mtime_ns]

    try:
        subprocess.run([*wrapper, *target["server_tasks"], "-PskipPlaytestSync",
                        "-PgameTestFilter=frenchies:*", *flags], cwd=ROOT, env=env, check=True)
    finally:
        reports = fresh(pattern)
        logs = fresh(log_pattern)
        if len(reports) == 1:
            shutil.copyfile(reports[0], output / "gametest.xml")
        if len(logs) == 1:
            shutil.copyfile(logs[0], output / "latest.log")
    if len(reports) != 1 or len(logs) != 1:
        raise ValueError(f"Expected one fresh GameTest report and log, got {reports} and {logs}")
    required = expectations(target) if providers else SHARED_CASES | {
        "frenchies:dog_treat_registration", "frenchies:frenchie_frontpack_right_click_equip",
        "frenchies:frenchie_unavailable_death",
    }
    if not providers and target["id"] == "1.21.1-neoforge":
        required.add("frenchies:create_absent")
    cases = verify(output / "gametest.xml", required | {"frenchies:provider_runtime"})
    marker = "Frenchies optional provider runtime: "
    entries = [line.split(marker, 1)[1] for line in
               (output / "latest.log").read_text(encoding="utf8", errors="replace").splitlines()
               if marker in line]
    if len(entries) != 1:
        raise ValueError(f"{output}: expected one optional provider runtime record")
    loaded = json.loads(entries[0])
    if set(loaded) != known or any(not version for version in loaded.values()):
        raise ValueError(f"{output}: expected providers {sorted(known)}, observed {loaded}")
    return loaded, sorted(name.removeprefix("frenchies:") for name in cases)


def build_hash(target):
    """Fingerprint the standalone classes and resources used by the development server."""
    build = ROOT / "versions" / target / "build"
    digest = hashlib.sha256()
    for source in ("classes/java/main", "resources/main"):
        files = sorted(p for p in (build / source).rglob("*") if p.is_file())
        if not files:
            raise ValueError(f"Missing {target} build output: {source}")
        for path in files:
            digest.update(path.relative_to(build).as_posix().encode() + b"\0")
            digest.update(hashlib.sha256(path.read_bytes()).digest())
    return digest.hexdigest()


def capture(target, output, offline):
    output.mkdir(parents=True)
    _, absent = capture_mode(target, output / "absent", False, offline)
    before = build_hash(target["id"])
    providers, tests = capture_mode(target, output / "present", True, offline)
    after = build_hash(target["id"])
    if before != after:
        raise ValueError("Adding providers changed the Frenchies build")
    result = dict(target=target["id"], providers=providers, tests=tests, absentTests=absent, status="passed",
                  order=["absent", "present"], builds={"absent": before, "present": after})
    (output / "result.json").write_text(json.dumps(result, indent=2) + "\n", encoding="utf8")


def lights(target, output, offline, renderer):
    output.mkdir(parents=True)
    args = ["pwsh", "-NoProfile", "-File", str(ROOT / "scripts/test_mining_light.ps1"),
            "-Target", target["minecraft"], "-Loader", target["loader"], "-Evidence", str(output)]
    if offline:
        args.append("-Offline")
    if renderer:
        require(target["minecraft"], target["loader"], {renderer})
        args.extend(["-Renderer", renderer])
    subprocess.run(args, cwd=ROOT, check=True)
    launch = (output / "phase-1.log").read_text(encoding="utf8", errors="replace")
    if "Minecraft playtest: mouse capture blocked, window hidden" not in launch:
        raise ValueError("Missing hidden-window mouse guard marker in the client launch log")
    providers = {}
    if renderer:
        log = (output / "latest.log").read_text(encoding="utf8", errors="replace")
        marker = f"Frenchies mining-light renderer {renderer}: "
        versions = [line.split(marker, 1)[1].strip() for line in log.splitlines() if marker in line]
        if len(versions) != 1 or not versions[0]:
            raise ValueError(f"Missing loaded {renderer} version in the client log")
        providers[renderer] = versions[0]
    result = dict(target=target["id"], providers=providers, native=True, tests=["mininglight"], status="passed")
    (output / "result.json").write_text(json.dumps(result, indent=2) + "\n", encoding="utf8")


def run(keys, *, lifecycle=False, providers=True, seed=None, steps=None):
    env = os.environ.copy()
    if seed is not None:
        env["FRENCHIES_LIFECYCLE_SEED"] = str(seed)
    if steps is not None:
        env["FRENCHIES_LIFECYCLE_STEPS"] = str(steps)
    targets = [TARGETS[k] for k in keys]
    previous = {p: p.stat().st_mtime_ns for t in targets for p in ROOT.glob(t["server_report"])}
    wrapper = [str(ROOT / "gradlew.bat")] if os.name == "nt" else ["bash", "gradlew"]
    tasks = [task for target in targets for task in target["server_tasks"]]
    flags = ["-PgameTestWaystones=true", "-PproviderSuite=true"] if providers else []
    selector = "frenchies:lifecycle_*" if lifecycle else "frenchies:*"
    subprocess.run([*wrapper, *tasks, "-PskipPlaytestSync", *flags,
                    f"-PgameTestFilter={selector}", "--continue"], cwd=ROOT, env=env, check=True)
    for target in targets:
        pattern = target["server_report"]
        fresh = [p for p in ROOT.glob(pattern) if previous.get(p) != p.stat().st_mtime_ns]
        if len(fresh) != 1:
            raise ValueError(f"Expected one fresh report matching {pattern}, got {fresh}")
        required = expectations(target) if providers else SHARED_CASES
        if lifecycle:
            required = {name for name in required if name.startswith("frenchies:lifecycle_")}
        verify(fresh[0], required)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("plan")
    cmd = commands.add_parser("run")
    cmd.add_argument("targets", choices=TARGETS, nargs="+")
    cmd.add_argument("--evidence", type=Path)
    cmd.add_argument("--offline", action="store_true")
    cmd = commands.add_parser("lights")
    cmd.add_argument("target", choices=TARGETS)
    cmd.add_argument("--evidence", type=Path, required=True)
    cmd.add_argument("--offline", action="store_true")
    cmd.add_argument("--renderer", choices=["sodium"])
    cmd = commands.add_parser("lifecycle", help="Run the interruption matrix and replayable lifecycle test")
    cmd.add_argument("targets", choices=TARGETS, nargs="+")
    cmd.add_argument("--providers", action="store_true", help="Load supported optional integrations")
    cmd.add_argument("--seed", type=int)
    cmd.add_argument("--steps", type=int)
    cmd = commands.add_parser("client")
    cmd.add_argument("target", choices=TARGETS)
    cmd.add_argument("scenario")
    cmd.add_argument("--provider", action="append", default=[])
    cmd.add_argument("--jar", action="append", default=[])
    args = parser.parse_args()
    if args.command == "plan":
        print(json.dumps({"include": [{"id": t["id"], "java": t["java"]} for t in TARGETS.values()]}))
    elif args.command == "lifecycle":
        if args.seed is not None and not -(2**63) <= args.seed < 2**63:
            parser.error("--seed must fit a signed 64-bit integer")
        if args.steps is not None and not 32 <= args.steps <= 100_000:
            parser.error("--steps must be between 32 and 100000")
        run(args.targets, lifecycle=True, providers=args.providers, seed=args.seed, steps=args.steps)
    elif args.command == "client":
        target = TARGETS[args.target]
        ids = set().union(*(jar_ids(jar, target["loader"]) for jar in args.jar))
        print(json.dumps(client(target["minecraft"], target["loader"], args.scenario, args.provider, ids)))
    elif args.command == "lights":
        if not args.evidence.is_absolute():
            parser.error("--evidence requires an absolute output path")
        lights(TARGETS[args.target], args.evidence, args.offline, args.renderer)
    elif args.evidence:
        if len(args.targets) != 1 or not args.evidence.is_absolute():
            parser.error("--evidence requires one target and an absolute output path")
        capture(TARGETS[args.targets[0]], args.evidence, args.offline)
    else:
        if args.offline:
            parser.error("--offline requires --evidence")
        run(args.targets)
