# Frenchies dedicated server benchmark

Use a disposable Minecraft Java 26.3 Fabric server initialized with Fabric API. Keep player saves and production servers separate. The benchmark mod forces chunks and builds a stone platform. It is a developer-only tool and never belongs in a release or modpack.

## Run

Use Java 25 and Python 3.11 or later. Start the reference server once to unpack libraries and process Fabric API, then shut it down. Point the runner at the closed installation with your existing EULA acceptance and a matching Frenchies build. The example uses Fabric Loader 0.20.1 and Fabric API 0.169.0+26.3.

From the Frenchies checkout in PowerShell, supply absolute paths for the workspace, reference installation, jar and a new results directory. The build consumes the mod jar for compilation only. The helper contains its own classes and Fabric metadata.

~~~powershell
$workspace = 'C:/code/minecraft/workspace'
$runtime = 'C:/test/26.3-fabric'
$jar = 'C:/test/frenchies-26.3-fabric-0.0.36.jar'
$out = 'C:/test/measurements'
$checkout = (Get-Location).Path
python -B scripts/benchmark/build.py $runtime "$out/probe" --frenchies $jar
$probe = "$out/probe/frenchies-benchmark.jar"
& "$workspace/Invoke-MinecraftCheck.ps1" -Checkout $checkout -Kind Headless -Run {
    python -B scripts/benchmark_server.py --runtime $runtime --jar $jar --probe $probe --output "$out/walk"
    if ($LASTEXITCODE) { throw 'Movement benchmark failed' }
    python -B scripts/benchmark_server.py --runtime $runtime --jar $jar --probe $probe --output "$out/route" --cases players courier --ticks 1000
    if ($LASTEXITCODE) { throw 'Courier benchmark failed' }
}
~~~

## Read the results

Each trial uses a fresh superflat world. The probe disables natural mob spawning before setup and waits for all nine forced chunks to tick. The warmup and final snapshots include the loaded entity counts by type. It discards warmup ticks and records the preceding completed tick from the vanilla server timing buffer at each end-of-tick callback. The CSV contains milliseconds spent ticking. It excludes the server's normal sleep between ticks. Compare median and p95 by round under similar host load. Check the raw logs and measured entity and loaded chunk counts before interpreting differences. Heap samples show used Java heap at two instants and depend on garbage collection.

- Compare baseline (Fabric API and the helper), empty (add Frenchies), five and twenty. The last two spawn untamed dogs with AI enabled and issue navigation targets every 40 ticks. Every dog must travel over one block in the measured window. The measurement includes issuing those paths.
- Compare players and courier separately. Both use two stationary survival players with embedded connections that discard outbound network traffic. The courier arm adds one tamed dog and sends sequential named bundles with seven amethyst shards across a 16-block route through the normal chooser and interaction handlers. Each counted completion requires acceptance and return of the same dog with no parcel, one matching bundle at the recipient and none at the sender. A dispatch may start during warmup. Only returns during the sample count, and at least two must complete. The fixture clears each verified receipt before sending the next parcel. A courier in transit may be absent from the final measured snapshot. After sampling stops, the last parcel and original courier must finish the route within 500 ticks. The settled snapshot records that final state. Those extra ticks and completions do not affect the reported timing or delivery count.

These costs describe the sampled server, workload and mod versions. They do not predict network latency, rendering, a modpack's full load or a safe dog limit for every server.
