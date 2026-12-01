# Exercise wheel assets

The wheel uses original Frenchies assets. No Create textures or models are redistributed.

- `src/neoforge/resources/assets/frenchies/models/block/exercise_wheel.json` is the stationary wooden pedestal and brass support.
- `src/neoforge/resources/assets/frenchies/models/item/exercise_wheel.json` is the inventory model.
- `ExerciseWheelRenderer.java` defines the rotating wooden slats, brass rims, rear spokes and hub as cuboids.
- The three `textures/block/exercise_wheel_*.png` images and `textures/entity/exercise_wheel.png` use an original oak/brass/iron palette with procedural grain and shading.

The drum's center is 18 model pixels above the block base. Its open front lets the dog remain visible. The real dog stands on the three-pixel pedestal; its existing running animation is enabled while the source is generating. Keep the Java geometry, stationary JSON model and texture UVs together when editing. Verify dog clearance and shaft alignment in the scripted wheel workshop before publishing a visual change.
