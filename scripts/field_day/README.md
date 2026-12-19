# Frenchie Field Day

Build a fresh Creative playtest world for the installed mods. The trailhead has toys and travel buttons. Use the mine stop for a dark ore lane and the snow garden for weather controls. The player starts beside bones at the trailhead. Biscuit’s practice kennel is to the west, the agility course is to the north, the fetch pond is to the east, and the workshop is to the southwest. The original Field Day save has its own name.

## Rebuild

Install [minecraft-workspace](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/test-worlds.md) or pass --tools pointing to its workspace/tools/playtest directory. Use Python 3.11+. For the 1.21.1 Create Yard use Java 21 and the NeoForge server and mod versions listed in [world.json](world.json).

```powershell
python -B scripts/field_day/build_world.py C:/path/to/server C:/exports/yard.zip --recipe scripts/field_day/world.json
```

For other combinations use the shared field_day.py with --minecraft, --loader and --frenchies pointing to this checkout. The workshop requires Create. On 1.21.1 use the crank and manual copper depot. Dog-powered wheels and hauling require Create Adapted. The station table below describes the full adapted yard. The NeoForge scripted client accepts a closed folder or a matching archive through -SourceWorld. With no custom providers it looks for Base-<target>-neoforge.zip in workspace/manual-playtests/frenchies-field-day, then Base-1.21.1.zip on that target, then the checkout's dev save.

For the original Open Yard use Java 25 and a configured NeoForge 26.1.2.129 dedicated-server directory with Frenchies, Create Adapted and its original asset jar, Farmer’s Delight, Waystones, Sophisticated Backpacks, and their dependencies. The runtime supplies its accepted `eula.txt`, `libraries`, `mods` and `create_original`.

```powershell
python scripts/field_day/build_world.py C:/path/to/server "C:/path/to/exports/Frenchie Field Day - Open Yard.zip"
```

Pass `--frenchies-jar <path>` to use another compatible NeoForge build in the private server. Pass `--work-dir <directory>` to choose where the temporary server copy and its logs are kept. Select a new output filename for each export.

The runner starts a loopback server, generates the terrain, builds the stations and validates them through server commands. It checks the two dogs and their saved homes, both ends of the agility course, the explorer map, and the two-stop schedule. For each dimension return it powers the real command block through its button, reads the command, and runs the same travel function on a test marker. It also activates the stockpile dropper, checks for one loose copper item and restocks the dropper before packaging the closed save.

## Station references

| Station | World position | Setup |
| --- | --- | --- |
| Trailhead | `0 64 6` | Spawn and destination of `/function fieldday:home`. |
| Home meadow | `-18 64 -9` | Biscuit’s bed, feeding station and toy basket in one practice area. |
| Agility | `-2 64 -32` | Barrel with a linked baton and a blank one. Five east-facing stops extend from x4 to x32 at z−36. |
| Fetch lawn | `15 64 -14` | Start stripe with 10- and 20-block markers to its east. The west bank of the pond is at x41. |
| Stockpile | `-42 63 36` | The gold block marks pickup. The receiving barrel at `-30 64 36` has an open west face. The dropper button at `-45 65 36` releases one **Yard copper** ingot. A second route can use the Create depot at `-30 64 44`. |
| Exercise wheel | `-45 64 26` | Wheel, output shaft and cog in the same open yard. |
| Conductor | `-20 64 35` | The Conductor kit contains leads and **Depot Loop**. Lead the dog, use the red seat at `-17 66 42`, assemble the glued cab at Kennel Depot, then use the schedule on the seated dog. The line runs to Pond Halt and back. |
| Natural village | `47 64 81` | Seed `7723119` generates a plains doghouse and a second resident. The village button or `/function fieldday:village` takes the player there. |
| Nether | `-2 65 4` and `-2 65 -2` | HOME buttons on both sides of the receiving portal. |
| End | `97 56 1` | HOME button ahead of the arrival point. |

`pack/data/fieldday/function/construct.mcfunction` places the fixtures. The playable save keeps the player shortcuts. Daylight, weather and natural mob spawning begin paused, inventory is retained on death, and the save begins without a player record.

## Add the mail and weather stations to an existing save

Close Open Yard and run the following from the Frenchies checkout. Use the Minecraft username of the player who should receive the mail. When the save contains several players, pass the selected player's UUID with `--owner-uuid`.

```powershell
python scripts/field_day/install_mail_stations.py "$env:APPDATA/ModrinthApp/profiles/26.1.2 NeoForge/saves/Frenchie Field Day - Open Yard" --owner-name j40climb
```

On the next world load, the dispatch barrel at `4 64 8` holds an apple bundle and an amethyst bundle. Use one on your tamed Frenchie and choose your mailbox. Open the mailbox at `23 64 8` to collect your package. Reopening the world preserves its inventory and the remaining supplies.

Push the trailhead button at `2 65 8` or run `/function fieldday:snow` to visit the snow garden. Call your dog, start snow at the button at `-49 65 -32`, and stand with him on the open snow near `-45 64 -40`. Compare his coat under the roof near `-50 64 -40`, then walk south into the warmer biome. The next two buttons clear the sky and start thunder. Use `/function fieldday:toggle_rain` anywhere to switch between precipitation and clear weather. The east button at `-40 65 -32` takes you home.
