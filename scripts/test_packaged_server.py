"""Check a packaged jar in a fresh dedicated server, then reopen the same save."""
import argparse
import asyncio
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
from urllib.request import urlretrieve

ROOT = Path(__file__).resolve().parents[1]
FLAT = ('level-type=minecraft:flat\ngenerator-settings={"biome":"minecraft:plains","layers":['
        '{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":2},'
        '{"block":"minecraft:grass_block","height":1}]}\n')
DOG = "@e[type=frenchies:frenchie,tag=packaged_check]"
UUID = re.compile(r"has the following entity data: \[I;\s*(-?\d+),\s*(-?\d+),\s*(-?\d+),\s*(-?\d+)\]")


def targets():
    rows = {}
    for target in json.loads((ROOT / ".github/mod-ci.json").read_text())["targets"]:
        key = target["id"]
        props = dict(line.split("=", 1) for line in
                     (ROOT / "versions" / key / "gradle.properties").read_text().splitlines()
                     if "=" in line and not line.startswith("#"))
        loader = target["loader"]
        assert key == f"{props['minecraft_version']}-{loader}"
        rows[key] = dict(target=key, minecraft=props["minecraft_version"], loader=loader,
                         java=str(target["java"]).splitlines()[0],
                         version=props["fabric_loader_version" if loader == "fabric" else "neo_version"],
                         api=props["fabric_api_version"] if loader == "fabric" else None)
    return rows


def install(server, spec, runtime):
    version = spec["version"]
    if runtime:
        for name in ("versions", "libraries", "server.jar", "fabric-server-launcher.properties"):
            src = runtime / name
            if src.is_dir():
                shutil.copytree(src, server / name)
            elif src.is_file():
                shutil.copyfile(src, server / name)
    if spec["loader"] == "fabric":
        api = f"fabric-api-{spec['api']}.jar"
        launcher = "fabric-server-launch.jar"
        if runtime:
            shutil.copyfile(runtime / launcher, server / launcher)
            shutil.copyfile(runtime / "mods" / api, server / "mods" / api)
        else:
            urlretrieve(f"https://meta.fabricmc.net/v2/versions/loader/{spec['minecraft']}/{version}/1.1.2/server/jar",
                        server / launcher)
            urlretrieve(f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{spec['api']}/{api}",
                        server / "mods" / api)
        return ["-jar", launcher]
    if not runtime:
        urlretrieve(f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{version}/neoforge-{version}-installer.jar",
                    server / "installer.jar")
        subprocess.run(["java", "-jar", "installer.jar", "--installServer"], cwd=server, check=True, timeout=480)
    platform = "win" if os.name == "nt" else "unix"
    return [f"@libraries/net/neoforged/neoforge/{version}/{platform}_args.txt"]


def require_runtime(spec, lines):
    mc, version = spec["minecraft"], re.escape(spec["version"])
    required = [rf"Starting minecraft server version {re.escape(mc)}\s*$"]
    if spec["loader"] == "fabric":
        required += [rf"Loading Minecraft {re.escape(mc)} with Fabric Loader {version}\s*$",
                     rf"\bfabric-api {re.escape(spec['api'])}\s*$"]
    else:
        required += [rf"NeoForge mod loading, version {version}, for MC {re.escape(mc)}\s*$"]
    for pattern in required:
        if not any(re.search(pattern, line) for line in lines):
            raise RuntimeError(f"Missing server startup evidence for {pattern}")


async def boot(server, launch, spec, previous=None):
    process = await asyncio.create_subprocess_exec(
        "java", "-Xmx2G", "-XX:ActiveProcessorCount=4", *launch, "nogui", cwd=server,
        stdin=asyncio.subprocess.PIPE, stdout=asyncio.subprocess.PIPE, stderr=asyncio.subprocess.STDOUT,
        limit=1024 * 1024)
    lines = []

    async def send(command):
        process.stdin.write((command + "\n").encode())
        await process.stdin.drain()

    async def until(pattern):
        while line := await process.stdout.readline():
            text = line.decode("utf-8", errors="replace").rstrip()
            print(text, flush=True)
            lines.append(text)
            if match := re.search(pattern, text):
                return match
        raise RuntimeError(f"Server exited while waiting for {pattern}")

    try:
        async with asyncio.timeout(300):
            await until(r'Done \(.*For help, type "help"')
            require_runtime(spec, lines)
            await send("forceload add 0 0")
            # Chunk generation and entity loading finish on different ticks.
            for _ in range(60):
                await send("execute if loaded 0 80 0 run say chunk_ready")
                await send("say checked_chunk")
                start = len(lines)
                await until(r"\[Server\] checked_chunk$")
                if any("[Server] chunk_ready" in line for line in lines[start:]):
                    break
                await asyncio.sleep(0.5)
            else:
                raise RuntimeError("Test chunk did not load")
            if previous is None:
                await send('summon frenchies:frenchie 0 80 0 {Tags:["packaged_check"],NoAI:1b,NoGravity:1b,Invulnerable:1b}')
                await until("Summoned new Frenchie")
            # Query each match separately so a duplicate cannot hide behind limit=1.
            for _ in range(60):
                start = len(lines)
                await send(f"execute as {DOG} run data get entity @s UUID")
                await send("say checked_identity")
                await until(r"\[Server\] checked_identity$")
                identities = UUID.findall("\n".join(lines[start:]))
                if len(identities) > 1:
                    raise RuntimeError(f"Duplicate tagged Frenchies: {identities}")
                if identities:
                    identity = list(map(int, identities[0]))
                    if previous is not None and identity != previous:
                        raise RuntimeError(f"Frenchie changed across restart: {previous} -> {identity}")
                    break
                await asyncio.sleep(0.5)
            else:
                raise RuntimeError("Expected exactly one tagged Frenchie with a UUID")
            await send("save-all flush")
            await until("Saved the game")
            await send("stop")
            await until("Stopping server")
            await process.stdout.read()
            if await process.wait():
                raise RuntimeError(f"Unclean server exit {process.returncode}")
            return identity
    finally:
        if process.returncode is None:
            process.kill()
            await process.communicate()


def configure_output():
    # Redirected Windows consoles may use cp1252, even for UTF-8 Java logs.
    # Preserve the original decoded line for assertions and escape only on output.
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(errors="backslashreplace")


def main():
    configure_output()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path, nargs="?")
    parser.add_argument("--matrix", action="store_true")
    parser.add_argument("--target", choices=targets())
    parser.add_argument("--runtime", type=Path, help="Prepared loader directory for a local replay")
    parser.add_argument("--report", type=Path)
    parser.add_argument("--revision", default=os.getenv("GITHUB_SHA"))
    args = parser.parse_args()
    if args.matrix:
        print(json.dumps({"include": list(targets().values())}))
        return
    if not args.jar or not args.target or not args.jar.is_file():
        parser.error("Provide the built mod jar and --target")
    if args.report and args.report.exists():
        parser.error("Use a fresh report path for each attempt")
    spec = targets()[args.target]
    with tempfile.TemporaryDirectory(prefix="frenchies-packaged-") as folder:
        server = Path(folder)
        mods = server / "mods"
        mods.mkdir()
        jar = mods / args.jar.name
        shutil.copyfile(args.jar, jar)
        launch = install(server, spec, args.runtime)
        (server / "eula.txt").write_text("eula=true\n")
        (server / "server.properties").write_text(
            "server-ip=127.0.0.1\nserver-port=0\nview-distance=3\nsimulation-distance=3\n"
            "level-seed=231934\npause-when-empty-seconds=-1\n" + FLAT)
        identity = asyncio.run(boot(server, launch, spec))
        restored = asyncio.run(boot(server, launch, spec, identity))
        receipt = dict(**spec, revision=args.revision, jar=jar.name, sha512=hashlib.sha512(jar.read_bytes()).hexdigest(),
                       summoned=identity, reopened=restored, status="PASS")
        if args.report:
            args.report.parent.mkdir(parents=True, exist_ok=True)
            with args.report.open("x", encoding="utf-8") as output:
                json.dump(receipt, output, indent=2)
        print(json.dumps(receipt))


if __name__ == "__main__":
    main()
