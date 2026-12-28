# Frenchies trailer production

[Production recipe](production.json) · [Script and voiceover](Script.txt) · [Workbench workflow](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-marketing.md)

The Switchback edition pairs a 14-second quick cut with a 26-second adventure film. Both use the Lantern Mine end card, an original Switchback instrumental, and warm cream pixel captions. Keep captions on the dark stepped panel with no accent word or terminal period. The treasure map caption sits at the top right. The thumbnail and animated glint are separate sources.

## Rebuild

Use the installed Minecraft workspace, the private media library and the recorded FFmpeg 6.0 essentials binary. From the workspace folder on Windows run these commands with an unused output directory for each new render.

```powershell
python -B tools/workbench.py marketing render frenchies --output .workbench/productions/frenchies/rebuild
python -B tools/workbench.py marketing verify frenchies --output .workbench/productions/frenchies/rebuild
python -B tools/workbench.py marketing package frenchies --output .workbench/productions/frenchies/rebuild
```

The recipe names 21 picture clips, two final lossless copies of the encoded mixes and a thumbnail. Its frame offsets are zero-based and lengths are at 30 fps. The six approved files include two films, two subtitle tracks, the thumbnail and script. Keep private correspondence, outreach lists, outtakes and test worlds outside the package.

## Source history

The release reference is [0.0.44](https://github.com/jeremyepling/frenchies/commit/a61e93900bdec14f31e2d7c1198c03b7b18dec33) on Minecraft 26.3 Fabric. Reuse of earlier footage was intentional.

- The two lamp shots use [the helmet glow render](https://github.com/jeremyepling/frenchies/commit/2f7ea3ea0d65d8eb1291e8af7035ebf9655807f5) with the cave-bright fixture. The timed reveal cuts between disabled and enabled configurations with different contrast grades. The lens itself glows in game.
- The other shots and artwork came from [the 0.0.43 edit](https://github.com/jeremyepling/frenchies/commit/2aa649d8e7b22479edfea13815a509cb36beda9d). Keep the boat occupied, dive underwater, follow the light, visit the End, roll in snow without the ball, hand the parcel to another player and play fetch. The longer story adds both map scenes.
- The camera moves and actions are staged. The archived sail, adventure, play, dispatch, parcel, snow, hop and cave fixtures belong in separate disposable checkouts at their original revisions. Review each before reuse. The standard couriermedia recording checks collection at a bed. It cannot replace the player handoff.
- The private archive includes the raw takes, earlier edits and title experiments. To refresh a model or outfit, review the affected cuts and end card against current gameplay, capture replacements and create a new edition. Do not relabel an older recording as a test of a newer build.
