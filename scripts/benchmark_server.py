"""Run matched, serial, isolated 26.3 Fabric server trials. No players' saves are copied."""
import argparse
import asyncio
import csv
import hashlib
import json
import math
from pathlib import Path
import re
import shutil
import statistics
import tempfile

from test_packaged_server import FLAT, install, require_runtime

CASES = {"baseline": -1, "empty": 0, "five": 5, "twenty": 20, "players": 0, "courier": 0}
SEED = 231934


def digest(path):
    return hashlib.sha512(path.read_bytes()).hexdigest()


async def run(args, name, folder):
    dogs = CASES[name]
    players = name in ("players", "courier")
    ticks = args.ticks
    spec = dict(minecraft="26.3", loader="fabric", version=args.loader, api=args.api)
    folder.mkdir(parents=True)
    with tempfile.TemporaryDirectory(prefix="bench-", dir=folder) as work:
        server = Path(work)
        mods = server / "mods"
        mods.mkdir()
        launch = install(server, spec, args.runtime)
        shutil.copyfile(args.probe, mods / args.probe.name)
        if dogs >= 0:
            shutil.copyfile(args.jar, mods / args.jar.name)
        shutil.copyfile(args.runtime / "eula.txt", server / "eula.txt")
        (server / "server.properties").write_text(
            f"level-seed={SEED}\ngenerate-structures=false\n"
            "server-ip=127.0.0.1\nserver-port=0\nview-distance=5\nsimulation-distance=5\n"
            "difficulty=peaceful\nspawn-animals=false\nspawn-monsters=false\n"
            "pause-when-empty-seconds=-1\nspawn-protection=0\n" + FLAT)
        process = await asyncio.create_subprocess_exec(
            "java", "-Xms1G", "-Xmx3G", "-XX:ActiveProcessorCount=4",
            f"-Dbench.dogs={dogs}", f"-Dbench.ticks={ticks}", f"-Dbench.warmup={args.warmup}",
            f"-Dbench.players={str(players).lower()}", f"-Dbench.courier={str(name == 'courier').lower()}",
            *launch, "nogui", cwd=server, stdin=asyncio.subprocess.PIPE, stdout=asyncio.subprocess.PIPE,
            stderr=asyncio.subprocess.STDOUT, limit=1024 * 1024)
        ok = False
        lines = []
        try:
            with (folder / "server.log").open("w", encoding="utf8") as log:
                async with asyncio.timeout(300 + (ticks + args.warmup) / 10):
                    while line := await process.stdout.readline():
                        line = line.decode(errors="replace").rstrip()
                        lines.append(line)
                        print(line, file=log, flush=True)
                        if "BENCH PASS " in line or "BENCH FAIL " in line:
                            print(name, line, flush=True)
                            ok = "BENCH PASS " in line
                            process.stdin.write(b"stop\n")
                            await process.stdin.drain()
                    if await process.wait() or not ok:
                        raise RuntimeError(f"{name} did not finish. Inspect {folder / 'server.log'}")
        finally:
            if process.returncode is None:
                process.kill()
                await process.communicate()
        require_runtime(spec, lines)
        for filename in ("bench.json", "bench.csv"):
            shutil.copyfile(server / filename, folder / filename)
        result = json.loads((folder / "bench.json").read_text())
        if (result["dogs"] != dogs or result["seed"] != SEED or result["movingDogs"] != max(dogs, 0)
                or result["ticks"] != ticks or result["warmup"] != args.warmup
                or (players and not result.get("players"))
                or (name == "courier" and not result.get("completedDeliveries", 0))):
            raise ValueError(f"Workload mismatch: {result}")
        with (folder / "bench.csv").open() as stream:
            rows = list(csv.DictReader(stream))
        samples = sorted(float(r["mspt"]) for r in rows)
        if ([int(r["tick"]) for r in rows] != list(range(1, ticks + 1))
                or not all(math.isfinite(x) and x > 0 for x in samples)):
            raise ValueError(f"Invalid tick samples in {folder}")
        result.update(spec, trial=folder.name, case=name, medianMs=statistics.median(samples),
                      p95Ms=samples[math.ceil(ticks * .95) - 1], maxMs=samples[-1],
                      errors=sum(bool(re.search(r"/(?:ERROR|FATAL)\]", line)) for line in lines),
                      probe=digest(args.probe), jar=digest(args.jar) if dogs >= 0 else None)
        (folder / "result.json").write_text(json.dumps(result, indent=2))
        return result


def main():
    p = argparse.ArgumentParser(description=__doc__)
    for key in ("runtime", "probe", "jar", "output"):
        p.add_argument("--" + key, type=Path, required=True)
    p.add_argument("--loader", default="0.20.1")
    p.add_argument("--api", default="0.169.0+26.3")
    p.add_argument("--warmup", type=int, default=200)
    p.add_argument("--ticks", type=int, default=600)
    p.add_argument("--cases", nargs="+", choices=CASES, default=list(CASES)[:4])
    p.add_argument("--rounds", type=int, default=2)
    args = p.parse_args()
    if args.rounds < 1 or len(set(args.cases)) != len(args.cases):
        p.error("Choose distinct cases and at least one round")
    args.output.mkdir(parents=True, exist_ok=False)
    results = []
    for i in range(args.rounds):
        for case in (args.cases if not i % 2 else reversed(args.cases)):
            results.append(asyncio.run(run(args, case, args.output / f"{i+1}-{case}")))
    (args.output / "summary.json").write_text(json.dumps(results, indent=2))


if __name__ == "__main__":
    main()
