"""Resolve the same optional integrations for local clients, Field Day and CI."""
import argparse
import json
import os
from pathlib import Path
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


def expectations(target):
    names = supported(target["minecraft"], target["loader"])
    tests = {"frenchie_unavailable_death", "dog_treat_registration"}
    for name in names:
        tests.update(PROVIDERS[name]["tests"])
    return {"frenchies:" + case for case in tests}


def verify(report, expected):
    cases = list(ET.parse(report).iter("testcase"))
    failed = {c.get("name") for c in cases if any(c.find(tag) is not None for tag in ("failure", "error", "skipped"))}
    missing = expected - {c.get("name") for c in cases}
    if failed or missing:
        raise ValueError(f"{report}: failed/skipped {sorted(failed)}, missing {sorted(missing)}")
    print(f"{report}: {len(cases)} passed including {len(expected)} required cases", flush=True)


def run(keys):
    targets = [TARGETS[k] for k in keys]
    previous = {p: p.stat().st_mtime_ns for t in targets for p in ROOT.glob(t["server_report"])}
    wrapper = [str(ROOT / "gradlew.bat")] if os.name == "nt" else ["bash", "gradlew"]
    tasks = [task for target in targets for task in target["server_tasks"]]
    subprocess.run([*wrapper, *tasks, "-PskipPlaytestSync", "-PgameTestWaystones=true",
                    "-PproviderSuite=true", "-PgameTestFilter=frenchies:*", "--continue"],
                   cwd=ROOT, check=True)
    for target in targets:
        pattern = target["server_report"]
        fresh = [p for p in ROOT.glob(pattern) if previous.get(p) != p.stat().st_mtime_ns]
        if len(fresh) != 1:
            raise ValueError(f"Expected one fresh report matching {pattern}, got {fresh}")
        verify(fresh[0], expectations(target))


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("plan")
    commands.add_parser("run").add_argument("targets", choices=TARGETS, nargs="+")
    cmd = commands.add_parser("client")
    cmd.add_argument("target", choices=TARGETS)
    cmd.add_argument("scenario")
    cmd.add_argument("--provider", action="append", default=[])
    cmd.add_argument("--jar", action="append", default=[])
    args = parser.parse_args()
    if args.command == "plan":
        print(json.dumps({"include": [{"id": t["id"], "java": t["java"]} for t in TARGETS.values()]}))
    elif args.command == "client":
        target = TARGETS[args.target]
        ids = set().union(*(jar_ids(jar, target["loader"]) for jar in args.jar))
        print(json.dumps(client(target["minecraft"], target["loader"], args.scenario, args.provider, ids)))
    else:
        run(args.targets)
