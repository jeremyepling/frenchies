"""Build only the test helper. Use an initialized 26.3 Fabric server with Fabric API."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import zipfile


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("server", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--jdk", type=Path)
    parser.add_argument("--frenchies", type=Path, required=True, help="26.3 Fabric Frenchies jar for compilation")
    args = parser.parse_args()
    server = args.server.resolve()
    classes = args.output.resolve() / "classes"
    classes.mkdir(parents=True, exist_ok=True)
    jars = [args.frenchies.resolve(), server / "versions/26.3/server-26.3.jar",
            *sorted((server / "libraries").rglob("*.jar")),
            *sorted((server / ".fabric/processedMods").glob("*.jar"))]
    if not jars[1].is_file() or not any("fabric-lifecycle-events" in p.name for p in jars):
        parser.error("Start the reference server once to unpack Minecraft and Fabric API.")
    javac = args.jdk / "bin/javac" if args.jdk else "javac"
    sources = Path(__file__).resolve().parent
    subprocess.run([str(javac), "-proc:none", "--release", "25", "-d", str(classes),
                    "-cp", os.pathsep.join(map(str, jars)), str(sources / "Bench.java"), str(sources / "BenchRoute.java")], check=True)
    jar = args.output / "frenchies-benchmark.jar"
    with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("fabric.mod.json", json.dumps({
            "schemaVersion": 1, "id": "frenchies_benchmark", "version": "1.0.0", "environment": "server",
            "entrypoints": {"server": ["bench.Bench"]},
            "depends": {"minecraft": "26.3", "fabric-api": "*"}
        }))
        for f in sorted((classes / "bench").glob("Bench*.class")):
            z.write(f, f.relative_to(classes))
    print(jar)


if __name__ == "__main__":
    main()
