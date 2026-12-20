# Frenchies server performance

On this PC, **20 moving Frenchies** took a median **0.52 ms** per server tick, with **0.87 ms** at the 95th percentile. With Frenchies installed and no dogs, the same trial measured **0.25 ms** median and **0.61 ms** p95. These are total server tick times. Use the comparison to plan your own pack test. Actual capacity depends on hardware and the rest of the pack.

## Moving dogs

We repeated this comparison with the other builds and server checks stopped. Every dog moved more than a block during sampling. Each trial used a fresh world, 200 warmup ticks and 600 measured ticks. The control had no Frenchies jar. All four included the same measurement helper.

| Workload | Round | Median ms | p95 ms | Worst ms | Ticks over 50 ms | Loaded chunks | Heap after warmup (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Fabric API control | 1 | 0.31 | 0.93 | 12.33 | 0 / 600 | 841 | 297 |
| Frenchies, no dogs | 1 | 0.25 | 0.61 | 7.51 | 0 / 600 | 841 | 305 |
| 5 moving dogs | 1 | 0.65 | 1.62 | 7.95 | 0 / 600 | 841 | 340 |
| 20 moving dogs | 1 | 0.52 | 0.87 | 2.43 | 0 / 600 | 841 | 363 |

The empty server with Frenchies and the control both measured below 1 ms at p95 in this run. The difference is too small to attribute to the mod. The 20-dog trial also measured faster than the five-dog trial. That order reversed under shared load, so these short runs cannot predict a cost per dog. The dogs were untamed and had AI enabled. The fixture requested a path every 40 ticks. There were no players, and the measured entity counts matched the number of dogs. Natural spawning was off. The 50 ms column shows slow ticks that a median or p95 can hide.

## Repeated parcel deliveries

Two stationary survival players stood 16 blocks apart. One trial added an owned dog carrying sequentially numbered bundles of seven amethyst shards. The helper used the normal chooser, send and acceptance handlers. Both trials included Frenchies. We reversed the order in round two, disabled natural spawning and checked the entity types. Each trial measured 1,000 ticks after 200 warmup ticks.

| Workload | Round | Median ms | p95 ms | Worst ms | Ticks over 50 ms | Loaded chunks | Heap after warmup (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| 2 players | 1 | 1.14 | 6.88 | 50.55 | 1 / 1000 | 1369 | 533 |
| 2 players | 2 | 0.84 | 2.91 | 40.92 | 0 / 1000 | 1369 | 544 |
| 2 players + 1 courier | 1 | 1.70 | 12.30 | 164.78 | 11 / 1000 | 1369 | 552 |
| 2 players + 1 courier | 2 | 0.86 | 2.63 | 33.06 | 0 / 1000 | 1369 | 565 |

The difference between the two workloads was much smaller in round two. A single slow tick reached 165 ms in the first courier trial. A sample this short cannot isolate the cause of that stall or establish a fixed cost per delivery.

The courier returned **3 times in round one** and **3 times in round two** during measurement. Each counted return required the original dog, an empty courier, the exact marked bundle at the recipient and no bundle at the sender. An in-flight trip could start during warmup. We finished and verified any final trip outside the sample. These tests used simulated connections that discarded outbound traffic and an Overworld route. They do not measure network latency, client rendering or Nether delivery.

## Earlier movement trials under shared load

Two rounds ran in opposite order while other server checks and builds used the PC. They show how much the same workload can vary. Each trial kept the intended entity count and 841 chunks. The server logged a missing flat-world layers setting at startup in all eight runs, including both controls. The confirmation run above used explicit layers. There were no in-sample errors in these walking trials.

| Workload | Round | Median ms | p95 ms | Worst ms | Ticks over 50 ms | Loaded chunks | Heap after warmup (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Fabric API control | 1 | 0.53 | 2.42 | 195.09 | 3 / 600 | 841 | 285 |
| Fabric API control | 2 | 0.47 | 2.52 | 58.98 | 1 / 600 | 841 | 290 |
| Frenchies, no dogs | 1 | 0.46 | 3.90 | 44.00 | 0 / 600 | 841 | 313 |
| Frenchies, no dogs | 2 | 0.66 | 4.18 | 56.31 | 1 / 600 | 841 | 300 |
| 5 moving dogs | 1 | 2.28 | 10.86 | 36.97 | 0 / 600 | 841 | 329 |
| 5 moving dogs | 2 | 1.91 | 9.07 | 67.26 | 2 / 600 | 841 | 323 |
| 20 moving dogs | 1 | 2.32 | 16.01 | 117.90 | 9 / 600 | 841 | 362 |
| 20 moving dogs | 2 | 2.22 | 13.87 | 60.03 | 1 / 600 | 841 | 356 |

## Reproduce the comparison

- Frenchies 0.0.36, Java Edition 26.3, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3 and Java 25. Windows PC with a Core i7-13700K. JVM settings were 1 GiB initial heap, 3 GiB maximum and four active processors.
- Superflat peaceful worlds, seed 231934, nine forced chunks, view and simulation distances of five. Times came from the server's completed tick buffer. Heap is used Java heap at one instant, including garbage awaiting collection.
- Follow the [benchmark instructions](../scripts/benchmark/README.md). Keep hardware, JVM, world settings and other workloads fixed for a comparison. Inspect the raw tick samples, entity counts and the server log before drawing conclusions.

[Modpack integration guide](modpack-integration.md)
