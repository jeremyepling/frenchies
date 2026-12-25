"""Durable, allowlisted evidence from a Frenchies loopback multiplayer attempt."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import re
import subprocess


ROLES = ("Server", "Owner", "Visitor")
SWIM = ("Owner/surface", "Owner/dive", "Visitor/first", "Visitor/blend", "Visitor/resurfaced")
GUARD = re.compile(r"Minecraft playtest: mouse capture blocked, window hidden \((?:SDL|GLFW)\)")
# Launchers print JVM arguments, paths and session information. Keep diagnostics only.
DIAGNOSTIC = re.compile(r"BUILD (?:FAILED|SUCCESSFUL)|^> Task |Exception\b|Error\b|/ERROR\]|/FATAL\]|"
                        r"\bat net\.j40climb\.frenchies\.|Minecraft playtest:|Assertion failed|"
                        r"Starting minecraft server version|Stopping server|Stopping!|Done \(")
PRIVATE = re.compile(r"(?i)token|secret|password|credential|bearer|authorization|cookie|session|"
                     r"authlib|user(?:name|id|properties)|private.key|--|://|@|[A-Z]:[\\/]|"
                     r"[/\\](?:users|home)[/\\]|(?:\d{1,3}\.){3}\d{1,3}:\d+|"
                     r"[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}|[0-9a-z_+=/-]{48,}")


def now():
    return datetime.now(timezone.utc).isoformat()


def provenance(checkout):
    def git(*args):
        return subprocess.check_output(["git", *args], cwd=checkout, stderr=subprocess.DEVNULL)

    revision = git("rev-parse", "HEAD").decode().strip()
    status = git("status", "--porcelain=v1", "-z", "--untracked-files=all")
    digest = hashlib.sha256(status)
    if status:
        digest.update(git("diff", "--no-ext-diff", "--binary", "HEAD"))
        for name in git("ls-files", "--others", "--exclude-standard", "-z").split(b"\0"):
            if name:
                path = checkout / name.decode("utf-8")
                if path.is_file() and not path.is_symlink():
                    with path.open("rb") as stream:
                        digest.update(hashlib.file_digest(stream, "sha256").digest())
    return {"revision": revision, "dirty": bool(status), "changesSha256": digest.hexdigest() if status else None}


def publish(directory, receipt):
    temp = directory / "manifest.tmp"
    temp.write_text(json.dumps(receipt, indent=2) + "\n", encoding="utf-8")
    temp.replace(directory / "manifest.json")


def begin(directory, checkout, scenario, target):
    directory.mkdir(parents=True, exist_ok=False)
    receipt = {"runId": directory.name, "scenario": scenario, "minecraft": target, "loader": "neoforge",
               "startedUtc": now(), "status": "INCOMPLETE", "stage": "setup",
               "expectedPhases": 2 if scenario in ("play", "whistle", "legacy", "playful") else 1}
    try:
        receipt.update(provenance(checkout))
    except (OSError, subprocess.CalledProcessError, UnicodeError):
        receipt.update(revision=None, dirty=None, changesSha256=None)
    publish(directory, receipt)


def archive_log(path, directory, guards):
    digest = hashlib.sha256()
    size = 0
    output = directory / path.name
    with path.open("rb") as stream, output.open("w", encoding="utf-8", newline="\n") as log:
        for raw in stream:
            digest.update(raw)
            size += len(raw)
            line = raw.decode("utf-8", "replace").strip()
            if GUARD.fullmatch(line):
                guards.append(line)
            if DIAGNOSTIC.search(line) and not PRIVATE.search(line):
                log.write(line[:1000] + "\n")
    return {"bytes": size, "sha256": digest.hexdigest(),
            "diagnosticsSha256": hashlib.sha256(output.read_bytes()).hexdigest()}


def finish(directory, root, stage):
    receipt = json.loads((directory / "manifest.json").read_text(encoding="utf-8"))
    missing, logs, markers, phases = [], {}, {}, []
    if not receipt["revision"]:
        missing.append("git provenance")

    def log(name, guards):
        try:
            logs[name] = archive_log(root / name, directory, guards)
            if not logs[name]["bytes"] and name.endswith(".log"):
                missing.append(name)
        except OSError:
            missing.append(name)

    def marker(name, required=True):
        source = root / name
        try:
            with source.open("rb") as stream:
                raw = stream.read(4097)
        except FileNotFoundError:
            if required:
                missing.append(name)
            return ""
        except OSError:
            missing.append(name)
            return ""
        value = raw.decode("utf-8", "replace").strip()
        if len(raw) > 4096 or not value:
            missing.append(name)
            return ""
        safe = "[redacted]" if PRIVATE.search(value) else value
        saved = directory / name
        saved.parent.mkdir(exist_ok=True)
        saved.write_text(safe, encoding="utf-8")
        markers[name] = safe
        return value

    log("prepare.log", [])
    failed = False
    for phase in range(1, receipt["expectedPhases"] + 1):
        ready = f"ready-{phase}"
        result = f"phase-{phase}.result"
        if marker(ready) not in ("", "ready"):
            missing.append(ready)
        value = marker(result)
        status = "PASS" if value == "PASS" else "FAIL" if re.match(r"^FAIL\b", value) else "INCOMPLETE"
        failed |= status == "FAIL"
        if value and status == "INCOMPLETE":
            missing.append(result)
        guards = {}
        for role in ROLES:
            excerpts = []
            for extension in ("log", "err"):
                log(f"{role}-{phase}.{extension}", excerpts)
            if role != "Server":
                guards[role] = excerpts
                if not excerpts:
                    missing.append(f"{role}-{phase} hidden window guard")
        phases.append({"phase": phase, "result": status, "guards": guards})

    if receipt["scenario"] == "swim":
        for name in SWIM:
            marker(name)
        failed |= bool(marker("Visitor/failure", required=False))

    if stage != "complete":
        missing.append("runner completion")
    status = "FAIL" if failed else "INCOMPLETE" if missing else "PASS"
    receipt.update(status=status, stage=stage, finishedUtc=now(), phases=phases,
                   markers=markers, logs=logs, missing=missing)
    publish(directory, receipt)
    return status


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("stage", choices=("begin", "setup", "prepare", "start", "run", "timeout", "result", "complete"))
    parser.add_argument("scenario", choices=("delivery", "play", "whistle", "legacy", "explorer", "playful", "swim"))
    parser.add_argument("target", choices=("1.21.1", "26.1.2", "26.3", "26.4.1"))
    parser.add_argument("run_id")
    args = parser.parse_args()
    if not re.fullmatch("[0-9a-f]{32}", args.run_id):
        parser.error("Invalid run ID")
    checkout = Path(__file__).resolve().parents[1]
    workspace = next((p / "workspace" for p in checkout.parents if (p / "workspace/Invoke-MinecraftCheck.ps1").is_file()), None)
    if not workspace:
        parser.error("Install the Minecraft workspace to archive multiplayer evidence.")
    directory = workspace / "evidence/frenchies/multiplayer" / args.run_id
    root = checkout / f"versions/{args.target}-neoforge/.tmp/{args.scenario}-multiplayer" / args.run_id
    if args.stage == "begin":
        begin(directory, checkout, args.scenario, args.target)
        print(f"Multiplayer evidence: {directory}")
        return 0
    status = finish(directory, root, args.stage)
    print(f"Multiplayer evidence {status}: {directory / 'manifest.json'}")
    return 0 if status == "PASS" else 1


if __name__ == "__main__":
    raise SystemExit(main())
