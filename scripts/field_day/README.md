# Frenchie Field Day

This fixture builds a fresh Creative world for Minecraft 26.1.2 NeoForge. The player starts at the welcome barrel with two untamed dogs available for adoption, one in the practice kennel and one at a naturally generated plains village.

## Rebuild the world

Use a configured Java 25 dedicated server with NeoForge 26.1.2.129, Frenchies, Create Adapted and its original asset jar, Farmer’s Delight, Waystones and its dependencies, and Sophisticated Backpacks and its core. The server runtime must contain its accepted `eula.txt`, `libraries`, `mods` and `create_original`. The console runner copies the required runtime files into a fresh directory under the system temporary directory, or under the directory you specify with `--work-dir`.

```powershell
python scripts/field_day/build_world.py C:/path/to/server "C:/path/to/exports/Frenchie Field Day.zip"
```

The runner starts a loopback server on an automatically assigned port, loads the required chunks and places the stations. It checks the game’s own readback before stopping the server and packaging the closed world. The output path must be new. The private server directory printed at startup retains its logs and raw save.

## Fixture layout

The function `fieldday:construct` places the stations once behind the `fieldday:build` guard. Its labeled sections follow the manual tour and use Minecraft’s native commands. The public save retains the navigation and time shortcuts. Run `/function fieldday:home` to return to spawn or use `/function fieldday:village` to visit the natural kennel.

Seed `7723119` generates the plains kennel around `47 64 81`. The practice bed is at `-10 64 -2`. The welcome barrel holds bones and a spare spawn egg. The course barrel at `-2 64 -18` has a prelinked baton and a blank one. The five east-facing stops span `4 64 -22` to `32 64 -22`. The deep end of the fetch pool lies east of `33 63 -9`.

Button pads lead to the outpost, village, gliding platform and End observation deck. The real Nether portal near `-21 64 5` has a paired receiving room. The two workshop train stations are bound to the same track graph. The ready-to-assemble cab has a glued seat, bogey and opposing controls. The supply barrel at `44 64 15` contains the round-trip schedule for Kennel Depot and Pond Halt.

The test world starts in daylight with time, weather and natural mob spawning paused. The bedtime and snow controls change the conditions locally for the tour. Inventory is retained on death. Each copy begins without player or ownership records.
