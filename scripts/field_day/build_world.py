"""Generate a closed Minecraft 26.1.2 NeoForge world in a private server copy."""
import argparse
import gzip
import json
import os
from pathlib import Path
import queue
import shutil
import subprocess
import tempfile
import threading
import time
import zipfile

WORLD = "Frenchie Field Day"
VERSION = "26.1.2.129"
BUILDER_FUNCTIONS = {"build.mcfunction", "construct.mcfunction"}

def server_properties():
    terrain = {
        "biome": "minecraft:plains", "features": False, "lakes": False,
        "layers": [
            {"block": "minecraft:bedrock", "height": 1},
            {"block": "minecraft:stone", "height": 123},
            {"block": "minecraft:dirt", "height": 3},
            {"block": "minecraft:grass_block", "height": 1},
        ],
        "structure_overrides": ["minecraft:villages"],
    }
    return "\n".join([
        "server-ip=127.0.0.1", "server-port=0", "online-mode=false", "view-distance=3",
        "simulation-distance=3", "spawn-protection=0", "pause-when-empty-seconds=-1",
        "gamemode=creative", "difficulty=easy", "level-seed=7723119", "level-type=minecraft:flat",
        f"level-name={WORLD}", "generator-settings=" + json.dumps(terrain, separators=(",", ":")), "",
    ])

def run_server(server, java):
    args_name = "win_args.txt" if os.name == "nt" else "unix_args.txt"
    args_file = f"libraries/net/neoforged/neoforge/{VERSION}/{args_name}"
    process = subprocess.Popen(
        [java, "-Xmx2G", "@" + args_file, "nogui"], cwd=server,
        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        text=True, encoding="utf8", errors="replace",
    )
    lines = queue.Queue()
    def read_log():
        for line in process.stdout:
            lines.put(line.rstrip())
        lines.put(None)
    threading.Thread(target=read_log, daemon=True).start()

    def send(command):
        process.stdin.write(command + "\n")
        process.stdin.flush()

    def wait_for(marker, timeout=180):
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            try:
                line = lines.get(timeout=max(0.1, deadline - time.monotonic()))
            except queue.Empty:
                break
            if line is None:
                raise RuntimeError("Server exited. See " + str(server / "logs/latest.log"))
            if "Failed to load function fieldday:" in line:
                raise RuntimeError(line + ". Check the installed providers.")
            if marker in line:
                return
        raise TimeoutError("Timed out waiting for " + marker)

    def probe(command, marker):
        for _ in range(50):
            send(command + " run say " + marker)
            try:
                wait_for("[Server] " + marker, 2)
                return
            except TimeoutError:
                continue
        raise RuntimeError("World readback failed for " + marker)

    try:
        wait_for('For help, type "help"')
        send("forceload add -32 -48 159 144")
        send("execute in minecraft:the_nether run forceload add -16 -16 15 15")
        send("execute in minecraft:the_end run forceload add 80 -16 111 15")
        probe("execute if loaded -28 64 -35 if loaded 138 64 25 if loaded 47 64 81"
              " in minecraft:the_nether if loaded -2 64 1"
              " in minecraft:the_end if loaded 101 55 2", "fieldday-loaded")
        send("function fieldday:build")
        probe("execute if data storage fieldday:site built"
              " if block 4 64 -22 frenchies:agility_hurdle[facing=east]"
              " if block 32 64 -22 frenchies:agility_tunnel[facing=east]"
              " if items block 20 64 15 container.4 minecraft:filled_map"
              " if items block 44 64 15 container.8 create:schedule"
              " if block 47 64 81 frenchies:dog_bed"
              " if entity @e[type=frenchies:frenchie,x=-10,y=64,z=-2,distance=..16,nbt={FrenchiePetBed:{pos:[I;-10,64,-2]}}]"
              " if entity @e[type=frenchies:frenchie,x=47,y=64,z=81,distance=..16,nbt={FrenchiePetBed:{pos:[I;47,64,81]}}]"
              " in minecraft:the_nether if block -2 65 1 minecraft:nether_portal"
              " in minecraft:the_end if block 101 56 2 minecraft:stone_button", "fieldday-built")
        for dim in ["overworld", "the_nether", "the_end"]:
            send(f"execute in minecraft:{dim} run forceload remove all")
        send("save-all flush")
        wait_for("Saved the game")
        send("stop")
        if process.wait(timeout=90):
            raise RuntimeError("Server exited with an error")
    finally:
        if process.poll() is None:
            try:
                send("stop")
                process.wait(timeout=30)
            except (OSError, subprocess.TimeoutExpired):
                process.kill()
                process.wait()

def export_world(world, output):
    # A dedicated server saves a Creative world with commands disabled in singleplayer.
    # Switch the existing BYTE tag after shutdown so the player's recovery shortcuts work.
    level = world / "level.dat"
    raw = gzip.decompress(level.read_bytes())
    disabled = b"\x01\x00\x0dallowCommands\x00"
    if raw.count(disabled) != 1:
        raise ValueError("Expected one Minecraft 26.1.2 allowCommands byte")
    level.write_bytes(gzip.compress(raw.replace(disabled, disabled[:-1] + b"\x01"), mtime=0))
    with zipfile.ZipFile(output, "x", zipfile.ZIP_DEFLATED, compresslevel=3) as archive:
        for file in sorted(world.rglob("*")):
            if file.is_file() and file.name not in BUILDER_FUNCTIONS | {"session.lock", "level.dat_old"}:
                archive.write(file, file.relative_to(world.parent))
    with zipfile.ZipFile(output) as archive:
        if archive.testzip() is not None:
            raise RuntimeError("World archive failed its CRC check")

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("runtime", type=Path, help="installed NeoForge dedicated-server directory with the provider mods")
    parser.add_argument("output", type=Path, help="new output zip path")
    parser.add_argument("--java", default="java", help="Java 25 executable")
    parser.add_argument("--work-dir", type=Path, help="parent directory for the private server copy")
    args = parser.parse_args()
    runtime = args.runtime.resolve()
    output = args.output.resolve()
    if output.exists():
        parser.error("Select a new output file")
    if not (runtime / "eula.txt").is_file() or "eula=true" not in (runtime / "eula.txt").read_text().splitlines():
        parser.error("Select a configured server runtime with its EULA already accepted")
    output.parent.mkdir(parents=True, exist_ok=True)
    # Keep failed server logs available for diagnosis.
    server = Path(tempfile.mkdtemp(prefix="field-day-", dir=args.work_dir))
    print("Private server", server, flush=True)
    for folder in ["libraries", "mods", "create_original"]:
        shutil.copytree(runtime / folder, server / folder)
    shutil.copyfile(runtime / "eula.txt", server / "eula.txt")
    (server / "server.properties").write_text(server_properties(), encoding="utf8")
    world = server / WORLD
    shutil.copytree(Path(__file__).with_name("pack"), world / "datapacks" / WORLD)
    run_server(server, args.java)
    export_world(world, output)
    print("Field Day world", output)

if __name__ == "__main__":
    main()
