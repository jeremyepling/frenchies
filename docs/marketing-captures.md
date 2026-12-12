# Historical Frenchies marketing captures

These scripted 26.3 NeoForge client scenes supplied the README media published in `2fba05e` and `ec162db`. They are kept on the capture branch for historical replay. Each selector opens a client, copies a closed save into a disposable game directory and records at 1600 × 900. The runner scripts the player and captures the game framebuffer.

Use a closed 26.3 save with a normal Overworld and End. The captain scene looks for clear water near the player and builds a pond if needed. The astronaut scene expects End stone on the surface at X=25, Z=26 and Y above 35. The save affects the terrain, lighting and composition of the shots. Use the original save to recreate those details.

From this checkout in PowerShell 7 with Java 25, run either of the standalone selectors.

```powershell
./scripts/test_dev_world.ps1 -Target 26.3 -Scenario marketingend -SourceWorld <closed-save-directory>
./scripts/test_dev_world.ps1 -Target 26.3 -Scenario marketingportraits -SourceWorld <closed-save-directory>
```

Each run prints its output directory under `versions/26.3-neoforge/.tmp/world-playtests`. Inside the selector's directory, `phase-1.result` records `PASS` or a failed assertion. `phase-1.log` contains the run log.

| Selector | Captures and checks |
| --- | --- |
| `marketingend` | `screenshots/astronaut-on-the-end-island.png` and 57 PNGs in `frames/astronaut-ducks`. The dog must show the astronaut outfit and a dragon duck. |
| `marketingportraits` | `screenshots/captain-close.png` and `screenshots/astronaut-close.png`. The captain must board with the player and wear the flotation vest. Both paddles must move before the captain portrait. The dog in the End must show the astronaut outfit. |
| `marketing` | Full sequence with `screenshots/captain-on-the-water.png`, 85 frames of `captain-rowing`, 145 frames of `squeaky-toy-anticipation`, 52 frames of `belly-rub-kicks` and the `marketingend` captures. The toy clip checks for a rear-up pose, and the belly rub clip checks for a kick. |

Historical standalone runs of `marketingend` and `marketingportraits` recorded `PASS`. The combined `marketing` selector uses the same invocation and has recorded failures during boat cleanup, while waiting for the astronaut outfit, and while checking the dragon duck. A failed run can leave captures from earlier scenes in the same directory.
