package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfitPreview;
import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderState;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderer;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackData;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.client.FrontpackAppearance;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.Marker;
//? if >=26.1 {
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
//?}
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static net.j40climb.frenchies.playtest.SwimPool.POOL;
import static net.j40climb.frenchies.playtest.SwimPool.deepPool;

/** Real client captures of adventure gear following the server's normal context checks. */
final class AdventureOutfitPlaytest {
    // Keep the floor, walls and full roof in one section, clear of the flat world's terrain.
    private static final BlockPos CAVE = new BlockPos(5, 132, 5);
    private static final BlockPos POOL_DECK = POOL.offset(0, 7, 1);
    private static final BlockPos SNOW = new BlockPos(5, 210, 5);
    private static final BlockPos NETHER = new BlockPos(5, 39, 5);
    private static final BlockPos NETHER_FAN_LAVA = NETHER.offset(1, -1, -1);
    private static final BlockPos END = new BlockPos(5, 180, 5);
    private static final BlockPos FLIGHT_PAD = new BlockPos(5, 235, 5);
    private static final BlockPos CAMERA_CAVE = CAVE.offset(-2, 1, 3);

    static void steps(Playtest test, int phase) {
        Playtest.require(phase == 1, "The adventure case runs in one client session");
        var dogId = new int[1];
        var settle = new int[1];
        mine(test, dogId, settle);
        dive(test, dogId);
        saddlebagsPortrait(test, dogId);
        hatPortraits(test, dogId);
        snow(test, dogId);
        visitNether(test, dogId);
        visitEnd(test, dogId);
    }

    static void nether(Playtest test, int phase) {
        Playtest.require(phase == 1, "The Nether case runs in one client session");
        test.server("Prepare a hidden observer with night vision in the disposable world", player -> {
            prepareObserver(player);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 6000, 0, false, false));
        });
        visitNether(test, new int[1]);
    }

    static void end(Playtest test, int phase) {
        Playtest.require(phase == 1, "The End case runs in one client session");
        test.server("Prepare a hidden observer in the disposable world", AdventureOutfitPlaytest::prepareObserver);
        visitEnd(test, new int[1]);
    }

    //? if >=26.1 {
    static void flight(Playtest test, int phase) {
        Playtest.require(phase == 1, "The adventure flight case runs in one client session");
        test.server("Use the front pack to pick up the fixture Frenchie", player -> {
            var level = PlaytestLevel.of(player).getServer().overworld();
            teleport(player, level, FLIGHT_PAD.south(2));
            level.getServer().setWeatherParameters(6000, 0, false, false);
            platform(level, FLIGHT_PAD, 4, Blocks.SMOOTH_STONE);
            pickUpFixtureDog(player);
        });
        test.awaitClient("Confirm the tracked player wears the pack with its dog", mc ->
                FrontpackAttachments.pack(mc.player).hasCarriedFrenchie());
        test.server("Mount the carrier on a harnessed Happy Ghast above the pad", player -> {
            var type =
                    //? if <26.3 {
                    EntityType.HAPPY_GHAST;
                    //?} else {
                    /*EntityTypes.HAPPY_GHAST;
                    *///?}
            var ghast = type.create(PlaytestLevel.of(player), EntitySpawnReason.COMMAND);
            Playtest.require(ghast != null, "Could not create a Happy Ghast");
            var harness =
                    //? if <26.3 {
                    Items.BLUE_HARNESS;
                    //?} else {
                    /*Items.HARNESS.blue();
                    *///?}
            ghast.setItemSlot(EquipmentSlot.BODY, new ItemStack(harness));
            ghast.setNoAi(true);
            ghast.snapTo(Vec3.atBottomCenterOf(FLIGHT_PAD.above(9)), 180, 0);
            Playtest.require(PlaytestLevel.of(player).addFreshEntity(ghast) && player.startRiding(ghast, true, false),
                    "Could not mount the Happy Ghast");
        });
        test.awaitClient("Observe the packed dog aboard the airborne Happy Ghast", mc ->
                mc.player.getVehicle() instanceof HappyGhast ghast && AdventureOutfit.isGhastFlying(ghast));
        carrierPortrait(test, "aviator-happy-ghast", 8);
        test.client("Restore the carrier's normal camera", FrontpackCloseups::restoreCamera);
        test.server("Dismount the carrier on the landing pad", player -> {
            player.stopRiding();
            teleport(player, PlaytestLevel.of(player), FLIGHT_PAD.south(2));
        });
        test.awaitClient("See the carrier stand on the pad while the dog stays packed", mc ->
                !mc.player.isPassenger() && mc.player.getY() < FLIGHT_PAD.getY() + 1
                        && FrontpackAttachments.pack(mc.player).hasCarriedFrenchie());
        carrierPortrait(test, "aviator-happy-ghast-landed", 5);
        carrierPortrait(test, "aviator-happy-ghast-rested", 55);
        test.client("Restore the carrier's normal camera", FrontpackCloseups::restoreCamera);
        carriedDive(test);
    }

    private static void carriedDive(Playtest test) {
        test.server("Enter the deep pool with the Frenchie still packed", player -> {
            deepPool(PlaytestLevel.of(player));
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false));
            teleport(player, PlaytestLevel.of(player), POOL);
        });
        test.awaitClient("Observe the carrier underwater with water two blocks above their eyes", mc ->
                mc.player.isEyeInFluid(FluidTags.WATER) && mc.level.getFluidState(
                        BlockPos.containing(mc.player.getEyePosition()).above(2)).is(FluidTags.WATER));
        test.client("Check the carried Frenchie's scuba helmet is selected in deep water",
                mc -> checkCarriedScuba(mc, true));
        carrierPortrait(test, "frontpack-scuba-deep-dive", 8);
        test.client("Restore the carrier's normal camera", FrontpackCloseups::restoreCamera);
        test.server("Surface onto the dry deck with the Frenchie still packed", player -> {
            var deck = POOL.above(7);
            platform(PlaytestLevel.of(player), deck, 3, Blocks.PRISMARINE_BRICKS);
            teleport(player, PlaytestLevel.of(player), deck);
        });
        test.awaitClient("Observe the carrier above water on the deck", mc ->
                mc.player.blockPosition().equals(POOL.above(7)) && !mc.player.isEyeInFluid(FluidTags.WATER));
        test.client("Check the carried Frenchie's scuba helmet clears on the deck",
                mc -> checkCarriedScuba(mc, false));
        carrierPortrait(test, "frontpack-scuba-surfaced", 8);
        test.client("Restore the carrier's normal camera", FrontpackCloseups::restoreCamera);
    }

    private static void checkCarriedScuba(Minecraft mc, boolean expected) {
        var pack = FrontpackAttachments.pack(mc.player);
        Playtest.require(pack.hasCarriedFrenchie(), "The Frenchie left the pack during the dive");
        Playtest.require((FrontpackAppearance.headwear(mc.player, pack) == AdventureOutfit.SCUBA) == expected,
                expected ? "The packed Frenchie did not equip its scuba helmet in deep water"
                        : "The packed Frenchie kept its scuba helmet after surfacing");
    }
    //?}

    static void carriedHeadwear(Playtest test, int phase) {
        Playtest.require(phase == 1, "The carried headwear case runs in one client session");
        var pickup = new long[1];
        test.server("Pick up the fixture Frenchie in the red front pack", player -> {
            var level = PlaytestLevel.of(player).getServer().overworld();
            teleport(player, level, FLIGHT_PAD.south(2));
            platform(level, FLIGHT_PAD, 4, Blocks.SMOOTH_STONE);
            pickUpFixtureDog(player);
            pickup[0] = FrontpackAttachments.pack(player).pickupTimestamp();
        });
        test.server("Take the packed Frenchie into a lit Nether alcove", player -> {
            var level = PlaytestLevel.of(player).getServer().getLevel(Level.NETHER);
            Playtest.require(level != null, "Missing Nether dimension");
            teleport(player, level, NETHER);
            prepareNetherAlcove(level);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false));
        });
        verifyCarriedHeadwear(test, Level.NETHER, Blocks.POLISHED_BLACKSTONE, NETHER, pickup, AdventureOutfit.NETHER);
        carrierPortrait(test, "frontpack-nether-goggles-front", 8, 0);
        carrierPortrait(test, "frontpack-nether-goggles-quarter", 5, 0.55);
        test.client("Restore the carrier's normal camera", FrontpackCloseups::restoreCamera);
        test.server("Take the same packed Frenchie onto a platform in the End", player -> {
            var level = PlaytestLevel.of(player).getServer().getLevel(Level.END);
            Playtest.require(level != null, "Missing End dimension");
            teleport(player, level, END);
            platform(level, END, 4, Blocks.END_STONE_BRICKS);
        });
        verifyCarriedHeadwear(test, Level.END, Blocks.END_STONE_BRICKS, END, pickup, AdventureOutfit.ASTRONAUT);
        carrierPortrait(test, "frontpack-end-space-helmet-front", 8, 0);
        carrierPortrait(test, "frontpack-end-space-helmet-quarter", 5, 0.55);
        test.client("Restore the carrier's normal camera", FrontpackCloseups::restoreCamera);
        test.server("Bring the same packed Frenchie back to the Overworld", player ->
                teleport(player, PlaytestLevel.of(player).getServer().overworld(), FLIGHT_PAD.south(2)));
        verifyCarriedHeadwear(test, Level.OVERWORLD, Blocks.SMOOTH_STONE, FLIGHT_PAD.south(2), pickup, AdventureOutfit.NONE);
        carrierPortrait(test, "frontpack-overworld-after-dimension-travel", 8, 0);
        test.client("Restore the carrier's normal camera", FrontpackCloseups::restoreCamera);
        carriedScubaPortraits(test, pickup);
    }

    private static void carriedScubaPortraits(Playtest test, long[] pickup) {
        test.server("Stage the packed Frenchie in a clear, lit dive pool", player -> {
            var level = PlaytestLevel.of(player);
            deepPool(level);
            for (BlockPos lamp : BlockPos.betweenClosed(POOL.offset(-2, -1, -2), POOL.offset(2, -1, 2))) {
                if (lamp.getX() != POOL.getX() && lamp.getZ() != POOL.getZ()) {
                    level.setBlockAndUpdate(lamp, Blocks.SEA_LANTERN.defaultBlockState());
                }
            }
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200, 0, false, false));
            teleport(player, level, POOL);
        });
        test.awaitClient("Wait for deep water over the carrier's eyes", mc ->
                mc.player.isEyeInFluid(FluidTags.WATER) && mc.level.getFluidState(
                        BlockPos.containing(mc.player.getEyePosition()).above(2)).is(FluidTags.WATER));
        verifyCarriedHeadwear(test, Level.OVERWORLD, Blocks.PRISMARINE, POOL, pickup, AdventureOutfit.SCUBA);
        test.client("Hide overlays for the underwater portraits", mc -> {
            //? if <26.3 {
            mc.options.hideGui = true;
            //?} else {
            /*if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            *///?}
            mc.getToastManager().clear();
        });
        // Let the bubbles from entering the pool dissipate before capturing either angle.
        carrierPortrait(test, "frontpack-scuba-helmet-front", 60, 0);
        carrierPortrait(test, "frontpack-scuba-helmet-quarter", 5, 0.55);
        test.client("Restore the carrier's normal camera", FrontpackCloseups::restoreCamera);
    }

    private static void pickUpFixtureDog(ServerPlayer player) {
        player.setGameMode(GameType.CREATIVE);
        FrontpackAttachments.setPack(player, FrontpackData.DEFAULT);
        player.getInventory().clearContent();
        var pack = new ItemStack(FrenchieRegistry.FRONT_PACK.get());
        pack.set(DataComponents.DYED_COLOR, new DyedItemColor(DyeColor.RED.getTextureDiffuseColor() & 0xFFFFFF));
        player.setItemSlot(EquipmentSlot.CHEST, pack);
        var dog = spawn(player, FLIGHT_PAD);
        player.setShiftKeyDown(true);
        OwnerMenu.perform(player, dog, OwnerMenu.Action.CARRY);
        player.setShiftKeyDown(false);
        Playtest.require(FrontpackAttachments.pack(player).hasCarriedFrenchie(),
                "The fixture carrier could not pick up its dog");
    }

    private static void verifyCarriedHeadwear(Playtest test, ResourceKey<Level> dimension, Block floor, BlockPos feet,
                                              long[] pickup, AdventureOutfit expected) {
        test.awaitClient("Observe the carrier on the " + dimension + " stage", mc ->
                mc.screen == null && mc.level.dimension().equals(dimension) && mc.player.blockPosition().equals(feet)
                        && mc.level.getBlockState(feet.below()).is(floor));
        test.awaitClient("Observe the red pack with the same carried Frenchie in " + dimension, mc -> {
            var pack = FrontpackAttachments.pack(mc.player);
            var worn = mc.player.getItemBySlot(EquipmentSlot.CHEST);
            return pack.hasCarriedFrenchie() && pack.pickupTimestamp() == pickup[0]
                    && worn.is(FrenchieRegistry.FRONT_PACK.get()) && worn.has(DataComponents.DYED_COLOR);
        });
        test.client("Check the carried " + expected + " headwear in " + dimension, mc -> {
            var actual = FrontpackAppearance.headwear(mc.player, FrontpackAttachments.pack(mc.player));
            Playtest.require(actual == expected, "Expected " + expected + " headwear in " + dimension + ", got " + actual);
        });
    }

    private static void carrierPortrait(Playtest test, String name, int wait) {
        carrierPortrait(test, name, wait, mc -> aimAtCarrier(mc, 0, 0.38));
    }

    private static void carrierPortrait(Playtest test, String name, int wait, double azimuth) {
        carrierPortrait(test, name, wait, mc -> aimAtCarrier(mc, azimuth, 0));
    }

    private static void carrierPortrait(Playtest test, String name, int wait, Consumer<Minecraft> aim) {
        var ready = new int[1];
        test.client("Position the carrier portrait camera for " + name, mc -> {
            aim.accept(mc);
            ready[0] = mc.player.tickCount + wait;
        });
        test.awaitClient("Settle the carrier portrait camera for " + name, mc -> {
            aim.accept(mc);
            return mc.player.tickCount >= ready[0];
        });
        test.screenshot(name, aim);
        test.awaitClient("See the carrier's red pack in " + name, mc ->
                carrierVisible(mc.gameDirectory.toPath().resolve("screenshots").resolve(name + ".png")));
    }

    private static void aimAtCarrier(Minecraft mc, double azimuth, double flightOffsetX) {
        var player = mc.player;
        var front = Vec3.directionFromRotation(0, player.yBodyRot);
        var targetOffset = new Vec3(0, 0.95, 0).add(front.scale(0.35));
        var right = new Vec3(-front.z, 0, front.x);
        var view = front.scale(Math.cos(azimuth)).add(right.scale(Math.sin(azimuth)));
        FrontpackCloseups.positionCamera(mc, targetOffset.add(view.scale(1.75)).add(flightOffsetX, 0.2, 0), targetOffset);
    }

    private static boolean carrierVisible(Path frame) {
        try {
            var image = ImageIO.read(frame.toFile());
            if (image == null) return false;
            int height = image.getHeight(), center = image.getWidth() / 2, red = 0;
            for (int y = height * 44 / 100; y < height * 72 / 100; y++) {
                for (int x = center - height / 6; x < center + height / 6; x++) {
                    int color = image.getRGB(x, y);
                    int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
                    // Exclude the brown Happy Ghast harness beneath the player.
                    if (r > g + 18 && r > b + 12 && g <= b + 8) red++;
                }
            }
            Playtest.require(red > height * height / 1500,
                    "The carrier's red pack is missing from " + frame.getFileName() + ": red pixels=" + red);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    static void miningLight(Playtest test) {
        String renderer = System.getenv("FRENCHIES_TEST_RENDERER");
        if (renderer != null) {
            test.client("Confirm that the requested renderer is loaded", mc -> {
                String version = PlaytestPlatform.loadedVersion(renderer);
                Playtest.require(version != null, "Missing renderer " + renderer);
                com.mojang.logging.LogUtils.getLogger().info("Frenchies mining-light renderer {}: {}", renderer, version);
            });
        }
        mine(test, new int[1], new int[1], true);
    }

    private static void mine(Playtest test, int[] dogId, int[] settle) {
        mine(test, dogId, settle, false);
    }

    private static void settleCaveLight(Playtest test, String stage) {
        var pending = new CompletableFuture<?>[1];
        test.server("Queue cave lighting after " + stage, player -> {
            // The entire room fits inside the chunk containing CAVE.
            var engine = PlaytestLevel.of(player).getChunkSource().getLightEngine();
            pending[0] = engine.waitForPendingTasks(SectionPos.blockToSectionCoord(CAVE.getX()),
                    SectionPos.blockToSectionCoord(CAVE.getZ()));
        });
        test.awaitServer("Wait for cave lighting after " + stage, player -> {
            if (!pending[0].isDone()) return false;
            pending[0].join();
            return true;
        });
    }

    private record CaveSample(BlockPos unexpectedBlock, int feetSky, int feetBlock, int headSky, int headBlock) {
        static CaveSample read(Level level) {
            BlockPos mismatch = null;
            for (var pos : BlockPos.betweenClosed(CAVE.offset(-4, -1, -4), CAVE.offset(4, 5, 4))) {
                boolean inside = Math.abs(pos.getX() - CAVE.getX()) <= 3 && Math.abs(pos.getZ() - CAVE.getZ()) <= 3
                        && pos.getY() >= CAVE.getY() && pos.getY() <= CAVE.getY() + 2;
                var state = level.getBlockState(pos);
                if (inside ? !state.isAir() : !state.is(Blocks.STONE)) {
                    mismatch = pos.immutable();
                    break;
                }
            }
            return new CaveSample(mismatch, level.getBrightness(LightLayer.SKY, CAVE),
                    level.getBrightness(LightLayer.BLOCK, CAVE), level.getBrightness(LightLayer.SKY, CAVE.above()),
                    level.getBrightness(LightLayer.BLOCK, CAVE.above()));
        }

        boolean dark() {
            return unexpectedBlock == null && feetSky == 0 && feetBlock == 0 && headSky == 0 && headBlock == 0;
        }
    }

    private static final class CaveBaseline {
        private long lastTick = Long.MIN_VALUE;
        private int consecutive;
        private CaveSample previous;

        boolean ready(Level level, String side, boolean observerPresent) {
            long tick = level.getGameTime();
            var sample = CaveSample.read(level);
            // Multiple polls can run in one server tick. A bad poll still breaks the streak.
            if (!observerPresent || !sample.dark()) consecutive = 0;
            else if (tick > lastTick) consecutive++;
            if (!sample.equals(previous) || consecutive > 0 && tick > lastTick) {
                com.mojang.logging.LogUtils.getLogger().info(
                        "Mining cave {} tick={} consecutive={} observerPresent={} {}",
                        side, tick, consecutive, observerPresent, sample);
            }
            previous = sample;
            lastTick = tick;
            return consecutive >= 3;
        }
    }

    private static void mine(Playtest test, int[] dogId, int[] settle, boolean checkConfig) {
        test.server("Build a solid stone enclosure with the observer on the roof", player -> {
            ServerLevel level = PlaytestLevel.of(player).getServer().overworld();
            prepareObserver(player);
            level.getServer().setWeatherParameters(6000, 0, false, false);
            for (BlockPos pos : BlockPos.betweenClosed(CAVE.offset(-4, -1, -4), CAVE.offset(4, 5, 4))) {
                level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
            teleport(player, level, CAVE.above(6));
        });
        settleCaveLight(test, "stone fill");
        test.server("Carve the enclosed cave", player -> {
            var level = PlaytestLevel.of(player);
            for (var pos : BlockPos.betweenClosed(CAVE.offset(-3, 0, -3), CAVE.offset(3, 2, 3))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        });
        settleCaveLight(test, "carving");
        test.server("Enter the sealed cave after carving", player ->
                teleport(player, PlaytestLevel.of(player), CAVE.south(2)));
        var serverBaseline = new CaveBaseline();
        var clientBaseline = new CaveBaseline();
        test.awaitServer("Wait for stable darkness in the sealed server cave", player ->
                serverBaseline.ready(PlaytestLevel.of(player), "server", player.blockPosition().closerThan(CAVE, 4)));
        test.awaitClient("Wait for stable darkness in the sealed client cave", mc ->
                clientBaseline.ready(mc.level, "client", mc.player.blockPosition().closerThan(CAVE, 4)));
        fixedCaveCamera(test, settle);
        test.screenshot("mining-cave-before-dog", mc -> {
            var sample = CaveSample.read(mc.level);
            Playtest.require(sample.dark(), "The client cave changed before capture: " + sample);
        });
        long[] stationedAt = new long[1];
        long[] nextSample = new long[1];
        test.server("Station the owner's Frenchie in the dark room", player -> {
            var sample = CaveSample.read(PlaytestLevel.of(player));
            Playtest.require(sample.dark(), "The server cave changed before the dog arrived: " + sample);
            var dog = spawn(player, CAVE);
            dog.setNoAi(true); // Keep the light source fixed while normal outfit and lamp updates run.
            dogId[0] = dog.getId();
            stationedAt[0] = System.nanoTime();
        });
        test.awaitServer("Confirm the dog equips its hat and enables level-11 light", player -> {
            FrenchieEntity dog = dog(player, dogId[0]);
            boolean ready = dog.adventureOutfit() == AdventureOutfit.MINING && dog.miningLightLevel() == 11;
            long elapsed = (System.nanoTime() - stationedAt[0]) / 1_000_000;
            if (ready || elapsed >= nextSample[0]) {
                nextSample[0] = elapsed + (elapsed < 3000 ? 500 : 3000);
                var level = PlaytestLevel.of(player);
                var eyes = BlockPos.containing(dog.getEyePosition());
                com.mojang.logging.LogUtils.getLogger().info(
                        "Mining fixture ms={} gameTime={} dogTicks={} eyes={} sky={} block={} depth={} water={} "
                                + "ownerResolved={} ownerAlive={} spectator={} distance={} staying={} outfits={} lamp={} outfit={} light={}",
                        elapsed, level.getGameTime(), dog.tickCount, eyes, level.getBrightness(LightLayer.SKY, eyes),
                        level.getBrightness(LightLayer.BLOCK, eyes),
                        level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, eyes.getX(), eyes.getZ()) - eyes.getY(),
                        dog.isInWater(), dog.getOwner() == player, player.isAlive(), player.isSpectator(),
                        dog.distanceTo(player), dog.isStayingAtPetBed(), CompanionSettings.automaticAdventureOutfits(),
                        CompanionSettings.miningHelmetDynamicLight(), dog.adventureOutfit(), dog.miningLightLevel());
            }
            return ready;
        });
        test.awaitClient("Wait for the synchronized mining hat and emitter", mc ->
                dog(mc, dogId[0], AdventureOutfit.MINING) != null);
        fixedCaveCamera(test, settle);
        test.screenshot("mining-cave-with-dog", mc -> requireStationaryMiner(dog(mc, dogId[0], AdventureOutfit.MINING)));
        test.client("Check that the helmet illuminates the wall behind the dog", mc -> {
            Path frames = mc.gameDirectory.toPath().resolve("screenshots");
            double before = wallBrightness(frames.resolve("mining-cave-before-dog.png"));
            double after = wallBrightness(frames.resolve("mining-cave-with-dog.png"));
            Playtest.require(after > before + 5, "The rear cave wall did not brighten: " + before + " -> " + after);
        });
        test.server("Confirm the lamp did not alter blocks or server light", player -> {
            var level = PlaytestLevel.of(player);
            Playtest.require(level.getBlockState(CAVE).isAir() &&
                            level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, CAVE) == 0,
                    "The mining lamp changed the server world");
        });
        test.server("Turn the stationary Frenchie around", player -> {
            var dog = dog(player, dogId[0]);
            requireStationaryMiner(dog);
            dog.snapTo(dog.position(), dog.getYRot() + 180, 0);
        });
        fixedCaveCamera(test, settle);
        test.screenshot("mining-cave-after-turn", mc -> requireStationaryMiner(dog(mc, dogId[0], AdventureOutfit.MINING)));
        test.server("Confirm the Frenchie stayed in place after turning", player ->
                requireStationaryMiner(dog(player, dogId[0])));
        test.client("Check that a turn does not change the brightness of the wall", mc -> {
            Path frames = mc.gameDirectory.toPath().resolve("screenshots");
            double facing = wallBrightness(frames.resolve("mining-cave-with-dog.png"));
            double turned = wallBrightness(frames.resolve("mining-cave-after-turn.png"));
            Playtest.require(Math.abs(facing - turned) <= 3, "The rear cave wall changed brightness: " + facing + " -> " + turned);
        });
        if (checkConfig) {
            test.server("Disable the mining light in the disposable client's Frenchies config", player ->
                    miningLightSetting(false));
            test.awaitServer("Confirm the helmet stays equipped while its lamp turns off", player -> {
                var dog = dog(player, dogId[0]);
                return dog.adventureOutfit() == AdventureOutfit.MINING && dog.miningLightLevel() == 0;
            });
            fixedCaveCamera(test, settle);
            test.screenshot("mining-cave-config-off");
            test.client("Check that disabling the lamp darkens the cave with the dog still present", mc -> {
                Path frames = mc.gameDirectory.toPath().resolve("screenshots");
                double before = wallBrightness(frames.resolve("mining-cave-before-dog.png"));
                double disabled = wallBrightness(frames.resolve("mining-cave-config-off.png"));
                Playtest.require(Math.abs(disabled - before) <= 5, "The cave stayed lit with the lamp disabled");
            });
            test.server("Face the stationary Frenchie straight toward the helmet camera", player -> {
                var dog = dog(player, dogId[0]);
                requireStationaryMiner(dog);
                dog.snapTo(dog.position(), 0, 0);
                dog.setYBodyRot(0);
                dog.setYHeadRot(0);
            });
            int[] previousFov = new int[1];
            test.client("Use a close field of view for the helmet pair", mc -> {
                previousFov[0] = mc.options.fov().get();
                mc.options.fov().set(40);
            });
            captureMiningLens(test, dogId, settle, "mining-lens-off", 0);

            test.server("Restore the mining-light setting", player -> miningLightSetting(true));
            test.awaitServer("Wait for the dog to emit light again", player -> dog(player, dogId[0]).miningLightLevel() == 11);
            captureMiningLens(test, dogId, settle, "mining-lens-on", 11);
            test.client("Check that the lens lights up without brightening the helmet shell or face", mc -> {
                Path frames = mc.gameDirectory.toPath().resolve("screenshots");
                MiningLensSample off = MiningLensSample.read(frames.resolve("mining-lens-off.png"));
                MiningLensSample on = MiningLensSample.read(frames.resolve("mining-lens-on.png"));
                Playtest.require(on.lens() > off.lens() + 30
                                && Math.abs(on.shell() - off.shell()) <= 10
                                && Math.abs(on.face() - off.face()) <= 10,
                        "Expected a brighter lens and steady adjacent surfaces: off=" + off + ", on=" + on);
                mc.options.fov().set(previousFov[0]);
            });
            fixedCaveCamera(test, settle);
            test.screenshot("mining-cave-config-on");
            test.client("Check that the cave lights up again after restoring the setting", mc -> {
                Path frames = mc.gameDirectory.toPath().resolve("screenshots");
                double before = wallBrightness(frames.resolve("mining-cave-before-dog.png"));
                double enabled = wallBrightness(frames.resolve("mining-cave-config-on.png"));
                Playtest.require(enabled > before + 5, "The lamp stayed dark after restoring the setting");
            });
        }
        test.server("Place a torch for a clear hat portrait", player ->
                PlaytestLevel.of(player).setBlockAndUpdate(CAVE.north(2), Blocks.TORCH.defaultBlockState()));
        portrait(test, dogId, AdventureOutfit.MINING, "mining-hard-hat", new Vec3(1.4, 0.8, 1.65));
        test.server("Remove the dog and the fixture torch from the cave", player -> {
            PlaytestLevel.of(player).removeBlock(CAVE.north(2), false);
            dog(player, dogId[0]).discard();
        });
        test.awaitClient("Confirm the fixture dog and its torch are absent", mc ->
                mc.level.getEntity(dogId[0]) == null && mc.level.getBlockState(CAVE.north(2)).isAir());
        fixedCaveCamera(test, settle);
        test.screenshot("mining-cave-after-dog");
        test.client("Check that the rear cave wall returns to its initial brightness", mc -> {
            Path frames = mc.gameDirectory.toPath().resolve("screenshots");
            double before = wallBrightness(frames.resolve("mining-cave-before-dog.png"));
            double after = wallBrightness(frames.resolve("mining-cave-after-dog.png"));
            Playtest.require(Math.abs(after - before) <= 5, "The rear cave wall stayed lit: " + before + " -> " + after);
        });
        restoreCamera(test);
    }

    private static void captureMiningLens(Playtest test, int[] dogId, int[] settle, String name, int light) {
        test.awaitClient("Wait for " + name + " in the client render state", mc -> {
            var dog = dog(mc, dogId[0], AdventureOutfit.MINING);
            return dog != null && dog.miningLightLevel() == light && Math.abs(dog.yBodyRot) < 1
                    && Math.abs(dog.getYHeadRot()) < 1;
        });
        test.client("Frame the center of the lens for " + name, mc -> {
            // A standing adult facing south has the lens just over half a block above its feet.
            Vec3 lens = Vec3.atBottomCenterOf(CAVE).add(0.024, 0.58, 0.45);
            camera(mc, lens.add(0, 0, 1.05), lens);
            settle[0] = mc.player.tickCount + 35;
        });
        test.awaitClient("Wait for the helmet camera to settle for " + name, mc -> mc.player.tickCount >= settle[0]);
        test.screenshot(name, mc -> {
            var dog = dog(mc, dogId[0], AdventureOutfit.MINING);
            requireStationaryMiner(dog);
            Playtest.require(dog.miningLightLevel() == light && Math.abs(dog.getYHeadRot()) < 1,
                    "The helmet state or facing changed before capturing " + name);
        });
    }

    private record MiningLensSample(double lens, double shell, double face) {
        static MiningLensSample read(Path png) {
            try {
                var image = ImageIO.read(png.toFile());
                int height = image.getHeight();
                int x = image.getWidth() / 2;
                int y = height / 2;
                int radius = Math.max(1, height / 80);
                // Use patches inside the lens, shell beside it, and forehead below the brim.
                double lens = patch(image, x, y, radius);
                double shell = (patch(image, x - height * 13 / 100, y, radius)
                        + patch(image, x + height * 13 / 100, y, radius)) / 2;
                double face = patch(image, x, y + height * 16 / 100, radius);
                return new MiningLensSample(lens, shell, face);
            } catch (IOException ex) {
                throw new IllegalStateException("Cannot read helmet evidence " + png.getFileName(), ex);
            }
        }

        private static double patch(java.awt.image.BufferedImage image, int centerX, int centerY, int radius) {
            double sum = 0;
            for (int y = centerY - radius; y <= centerY + radius; y++) {
                for (int x = centerX - radius; x <= centerX + radius; x++) {
                    int pixel = image.getRGB(x, y);
                    sum += ((pixel >> 16 & 255) + (pixel >> 8 & 255) + (pixel & 255)) / 3.0;
                }
            }
            int width = 2 * radius + 1;
            return sum / (width * width);
        }
    }

    private static void requireStationaryMiner(FrenchieEntity dog) {
        Playtest.require(dog != null, "The mining Frenchie was missing or lost its hat");
        var expected = Vec3.atBottomCenterOf(CAVE);
        Playtest.require(dog.position().equals(expected),
                "The mining Frenchie moved from " + expected + " to " + dog.position());
    }

    private static void miningLightSetting(boolean enabled) {
        Path config = Minecraft.getInstance().gameDirectory.toPath().resolve("config");
        try {
            java.nio.file.Files.writeString(config.resolve("frenchies.properties"),
                    "miningHelmetDynamicLight=" + enabled + System.lineSeparator());
            net.j40climb.frenchies.common.entity.frenchie.CompanionSettings.load(config);
        } catch (IOException error) {
            throw new IllegalStateException("Cannot write mining-light fixture settings", error);
        }
    }

    private static void fixedCaveCamera(Playtest test, int[] settle) {
        test.client("Fix the observer at the same point and angle in the cave", mc -> {
            camera(mc, Vec3.atCenterOf(CAMERA_CAVE).add(0, 0.4, 0), Vec3.atBottomCenterOf(CAVE).add(0, 0.55, 0));
            settle[0] = mc.player.tickCount + 35;
        });
        test.awaitClient("Wait for the cave renderer to settle", mc -> mc.player.tickCount >= settle[0]);
    }

    private static double wallBrightness(Path png) {
        try {
            var image = ImageIO.read(png.toFile());
            double sum = 0;
            int count = 0;
            // This band lies above the dog and below the ceiling in the fixed cave view.
            for (int y = image.getHeight() / 4; y < image.getHeight() * 7 / 20; y++) {
                for (int x = image.getWidth() * 2 / 5; x < image.getWidth() * 3 / 5; x++) {
                    int pixel = image.getRGB(x, y);
                    sum += ((pixel >> 16 & 255) + (pixel >> 8 & 255) + (pixel & 255)) / 3.0;
                    count++;
                }
            }
            return sum / count;
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read cave evidence " + png.getFileName(), ex);
        }
    }

    private static void dive(Playtest test, int[] dogId) {
        test.server("Build a deep clear pool and have the owner enter it", player -> {
            var level = PlaytestLevel.of(player);
            deepPool(level);
            teleport(player, level, POOL.south(2));
            dogId[0] = spawn(player, POOL).getId();
        });
        portrait(test, dogId, AdventureOutfit.SCUBA, "scuba-underwater-front", new Vec3(1.4, 0.55, 1.5));
        portrait(test, dogId, AdventureOutfit.SCUBA, "scuba-underwater-flippers", new Vec3(1.6, 0.6, -1.1));
        restoreCamera(test);
        test.server("Move the owner and Frenchie to the dry pool deck", player -> {
            platform(PlaytestLevel.of(player), POOL_DECK, 3, Blocks.PRISMARINE_BRICKS);
            teleport(player, PlaytestLevel.of(player), POOL_DECK.south());
            dog(player, dogId[0]).snapTo(Vec3.atBottomCenterOf(POOL_DECK), 0, 0);
        });
        portrait(test, dogId, AdventureOutfit.NONE, "scuba-surfaced", new Vec3(1.4, 0.8, 1.65));
        restoreCamera(test);
    }

    private static void saddlebagsPortrait(Playtest test, int[] dogId) {
        var offset = new Vec3(1.65, 0.65, -0.75);
        test.awaitClient("Set the client-only saddlebags preview on the dry dog", mc -> {
            var dog = dog(mc, dogId[0], AdventureOutfit.NONE);
            if (dog == null) return false;
            dog.syncBackpack(new ItemStack(Items.LEATHER));
            Playtest.require(renderState(mc, dog).hasBackpack, "The renderer did not accept the saddlebags preview");
            return true;
        });
        portrait(test, dogId, AdventureOutfit.NONE, "saddlebags-visual-preview", offset);
        restoreCamera(test);
        test.awaitClient("Clear the saddlebags preview and verify the renderer state", mc -> {
            var dog = dog(mc, dogId[0], AdventureOutfit.NONE);
            if (dog == null) return false;
            dog.syncBackpack(ItemStack.EMPTY);
            Playtest.require(!renderState(mc, dog).hasBackpack, "The renderer kept the saddlebags after clearing the preview");
            return true;
        });
    }

    private static void hatPortraits(Playtest test, int[] dogId) {
        var activeMap = new ItemStack[1];
        test.server("Keep the Frenchie in one position for the hat portraits", player -> {
            var dog = dog(player, dogId[0]);
            dog.setNoAi(true);
            dog.snapTo(Vec3.atBottomCenterOf(POOL_DECK), 0, 0);
        });
        hatPortrait(test, dogId, "captain-hat-fit", AdventureOutfit.CAPTAIN, ExplorerOutfit.NONE, false);
        test.server("Show the Frenchie a treasure map", player ->
                activeMap[0] = showPortraitMap(player, dog(player, dogId[0]), ExplorerOutfit.PIRATE));
        hatPortrait(test, dogId, "pirate-hat-fit", AdventureOutfit.NONE, ExplorerOutfit.PIRATE, false);
        test.server("Show the Frenchie a village map", player ->
                activeMap[0] = showPortraitMap(player, dog(player, dogId[0]), ExplorerOutfit.EXPLORER));
        hatPortrait(test, dogId, "explorer-hat-fit", AdventureOutfit.NONE, ExplorerOutfit.EXPLORER, false);
        hatPortrait(test, dogId, "winter-explorer-fit", AdventureOutfit.WINTER, ExplorerOutfit.EXPLORER, false);
        test.server("Show the same village map again to clear its route", player ->
                showPortraitMap(player, dog(player, dogId[0]), activeMap[0]));
        hatPortrait(test, dogId, "engineer-cap-fit", AdventureOutfit.NONE, ExplorerOutfit.NONE, true);
        hatPortrait(test, dogId, "engineer-scuba-override", AdventureOutfit.SCUBA, ExplorerOutfit.NONE, true);
        test.client("Clear the client-only hat and engineer previews", mc -> {
            if (mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog) {
                AdventureOutfitPreview.apply(dog, AdventureOutfit.NONE);
                dog.syncLogistics(false, false, ItemStack.EMPTY);
            }
        });
        restoreCamera(test);
    }

    private static ItemStack showPortraitMap(ServerPlayer player, FrenchieEntity dog, ExplorerOutfit outfit) {
        BlockPos marker = POOL_DECK.north(24);
        var map = MapItem.create(PlaytestLevel.of(player), marker.getX(), marker.getZ(), (byte) 2, true, true);
        MapItemSavedData.addTargetDecoration(map, marker, "+", outfit == ExplorerOutfit.PIRATE
                ? MapDecorationTypes.RED_X : MapDecorationTypes.PLAINS_VILLAGE);
        showPortraitMap(player, dog, map);
        return map;
    }

    private static void showPortraitMap(ServerPlayer player, FrenchieEntity dog, ItemStack map) {
        var held = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, map);
        var result = dog.mobInteract(player, InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        Playtest.require(result.consumesAction(), "The Frenchie rejected the portrait map");
    }

    private static void hatPortrait(Playtest test, int[] dogId, String name, AdventureOutfit outfit,
                                    ExplorerOutfit map, boolean engineer) {
        test.awaitClient("Prepare the Frenchie and camera for " + name, mc -> {
            if (!(mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog) || dog.explorerOutfit() != map
                    || !dog.blockPosition().equals(POOL_DECK)) return false;
            AdventureOutfitPreview.apply(dog, outfit);
            dog.syncLogistics(engineer, false, ItemStack.EMPTY);
            var state = renderState(mc, dog);
            Playtest.require(state.outfit == outfit && state.explorerOutfit == map && state.logisticsAssigned == engineer,
                    "The renderer did not receive the intended outfit for " + name);
            if (map == ExplorerOutfit.EXPLORER) {
                Playtest.require(dog.getMouthItem().isEmpty(), "The Explorer portrait needs a free mouth for the map roll");
            }
            Vec3 target = Vec3.atBottomCenterOf(POOL_DECK).add(0, 0.5, 0);
            camera(mc, target.add(1.15, 0.62, 1.65), target);
            return true;
        });
        test.settleFrames(3);
        test.screenshot(name);
    }

    private static void snow(Playtest test, int[] dogId) {
        test.server("Stage an exposed snowy-plains platform for real snowfall", player -> {
            var level = PlaytestLevel.of(player);
            dog(player, dogId[0]).discard();
            teleport(player, level, SNOW.south(2));
            platform(level, SNOW, 5, Blocks.SNOW_BLOCK);
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack().withLevel(level),
                    "fillbiome 0 204 0 10 220 10 minecraft:snowy_plains");
            level.getServer().setWeatherParameters(0, 6000, true, false);
            dogId[0] = spawn(player, SNOW).getId();
        });
        portrait(test, dogId, AdventureOutfit.WINTER, "winter-scarf-and-boots", new Vec3(1.45, 0.8, 1.8));
        test.awaitClient("Observe snowfall grow into visible layers on the coat", mc -> {
            FrenchieEntity dog = dog(mc, dogId[0], AdventureOutfit.WINTER);
            return dog != null && dog.snowLayer() >= 4;
        });
        portrait(test, dogId, AdventureOutfit.WINTER, "winter-accumulated-coat", new Vec3(1.45, 1.0, 1.8));
        restoreCamera(test);
        test.server("Shelter the snowy Frenchie under a roof without stopping the weather", player -> {
            for (BlockPos pos : BlockPos.betweenClosed(SNOW.offset(-4, 3, -4), SNOW.offset(4, 3, 4))) {
                PlaytestLevel.of(player).setBlockAndUpdate(pos, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            Playtest.require(dog(player, dogId[0]).snowLayer() >= 4, "Snow vanished upon entering shelter");
        });
        test.awaitClient("See the snow melt while the sheltered Frenchie keeps its winter outfit", mc -> {
            FrenchieEntity dog = dog(mc, dogId[0], AdventureOutfit.WINTER);
            return dog != null && dog.snowLayer() <= 2;
        });
        portrait(test, dogId, AdventureOutfit.WINTER, "winter-sheltered-coat", new Vec3(1.45, 1.0, 1.8));
        restoreCamera(test);
    }

    private static void visitNether(Playtest test, int[] dogId) {
        test.server("Stage the owner and Frenchie in a softly lit Nether alcove", player -> {
            if (dogId[0] != 0) dog(player, dogId[0]).discard();
            ServerLevel level = PlaytestLevel.of(player).getServer().getLevel(Level.NETHER);
            Playtest.require(level != null, "Missing Nether dimension");
            teleport(player, level, NETHER.south(2));
            prepareNetherAlcove(level);
            var dog = spawn(player, NETHER);
            // Keep the subject at the mark while its normal heat sampling still runs.
            dog.setOrderedToSit(true);
            dogId[0] = dog.getId();
            for (BlockPos pos : BlockPos.withinManhattan(NETHER, 3, 2, 3)) {
                Playtest.require(pos.distManhattan(NETHER) > 3 || !level.getFluidState(pos).is(FluidTags.LAVA),
                        "Lava already reaches the cold fan test mark at " + pos);
            }
        });
        portrait(test, dogId, AdventureOutfit.NETHER, "nether-goggles", new Vec3(1.4, 0.75, 1.7));
        waitForFanRate(test, dogId, false);
        portrait(test, dogId, AdventureOutfit.NETHER, "nether-cooler-front-quarter", new Vec3(1.0, 0.54, 1.1));
        portrait(test, dogId, AdventureOutfit.NETHER, "nether-cooler-fan-and-reservoir", new Vec3(-1.14, 0.62, 0.48));
        var fanView = new Vec3(1.0, 1.45, -1.9);
        portrait(test, dogId, AdventureOutfit.NETHER, "nether-fan", fanView);
        test.server("Add a contained lava pocket level with the platform floor", player -> {
            var level = PlaytestLevel.of(player);
            var dog = dog(player, dogId[0]);
            Playtest.require(dog.blockPosition().equals(NETHER), "The fan portrait dog left its mark: " + dog.blockPosition());
            level.setBlockAndUpdate(NETHER_FAN_LAVA.below(), Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            level.setBlockAndUpdate(NETHER_FAN_LAVA, Blocks.LAVA.defaultBlockState());
            int distance = dog.blockPosition().distManhattan(NETHER_FAN_LAVA);
            Playtest.require(distance == 3 && level.getFluidState(NETHER_FAN_LAVA).is(FluidTags.LAVA),
                    "The lit lava source must be at distance three from the fan portrait dog, got " + distance);
        });
        test.awaitClient("See the real lava source within the fan's heat range",
                mc -> mc.level.getFluidState(NETHER_FAN_LAVA).is(FluidTags.LAVA));
        waitForFanRate(test, dogId, true);
        portrait(test, dogId, AdventureOutfit.NETHER, "nether-fan-near-lava", fanView);
        restoreCamera(test);
    }

    private static void prepareNetherAlcove(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(NETHER.offset(-6, -1, -6), NETHER.offset(6, 5, 6))) {
            int x = pos.getX() - NETHER.getX();
            int y = pos.getY() - NETHER.getY();
            int z = pos.getZ() - NETHER.getZ();
            boolean shell = Math.abs(x) == 6 || Math.abs(z) == 6 || y == 5;
            Block material = shell || y == -1 ? Blocks.NETHERRACK : Blocks.AIR;
            if (y == -1 && Math.abs(x) <= 2 && z >= -2) {
                material = (x + z) % 3 == 0 ? Blocks.POLISHED_BLACKSTONE : Blocks.BLACKSTONE;
            }
            level.setBlock(pos, material.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (BlockPos pos : BlockPos.betweenClosed(NETHER.offset(-4, -2, -5), NETHER.offset(4, -1, -4))) {
            Block material = pos.getY() == NETHER.getY() - 2 ? Blocks.NETHERRACK : Blocks.LAVA;
            level.setBlockAndUpdate(pos, material.defaultBlockState());
        }
        for (BlockPos pos : BlockPos.betweenClosed(NETHER.offset(-4, 0, -5), NETHER.offset(-4, 3, -5))) {
            level.setBlockAndUpdate(pos, Blocks.BASALT.defaultBlockState());
        }
        for (BlockPos pos : BlockPos.betweenClosed(NETHER.offset(4, 0, -4), NETHER.offset(4, 2, -4))) {
            level.setBlockAndUpdate(pos, Blocks.BASALT.defaultBlockState());
        }
        level.setBlockAndUpdate(NETHER.offset(-2, 2, 3), Blocks.SHROOMLIGHT.defaultBlockState());
        level.setBlockAndUpdate(NETHER.offset(3, 2, 3), Blocks.SHROOMLIGHT.defaultBlockState());
    }

    private static void waitForFanRate(Playtest test, int[] dogId, boolean hot) {
        var previousTick = new int[]{-1};
        var previousAngle = new float[1];
        test.awaitClient(hot ? "Observe the fan accelerate near lava" : "Observe the fan turning away from lava", mc -> {
            var dog = dog(mc, dogId[0], AdventureOutfit.NETHER);
            if (dog == null || dog.tickCount == previousTick[0]) return false;
            Playtest.require(dog.blockPosition().equals(NETHER) && !dog.isInLava() && !dog.isOnFire(),
                    "The fan portrait needs a dry dog on its mark: " + dog.blockPosition());
            var state = renderState(mc, dog);
            float fullTurn = (float) (2 * Math.PI);
            float step = (state.fanAngle - previousAngle[0] + fullTurn) % fullTurn;
            boolean successive = dog.tickCount == previousTick[0] + 1;
            previousTick[0] = dog.tickCount;
            previousAngle[0] = state.fanAngle;
            return successive && (hot ? step > 0.65F : step > 0.15F && step < 0.5F);
        });
    }

    private static void visitEnd(Playtest test, int[] dogId) {
        test.server("Stage the owner and Frenchie above the End island", player -> {
            if (dogId[0] != 0) dog(player, dogId[0]).discard();
            ServerLevel level = PlaytestLevel.of(player).getServer().getLevel(Level.END);
            Playtest.require(level != null, "Missing End dimension");
            teleport(player, level, END.south(2));
            platform(level, END, 4, Blocks.END_STONE_BRICKS);
            dogId[0] = spawn(player, END).getId();
        });
        portrait(test, dogId, AdventureOutfit.ASTRONAUT, "end-astronaut-visor", new Vec3(1.4, 0.8, 1.65));
        test.server("Stage a dragon passing directly over the Frenchie", player -> {
            var type =
                    //? if <26.3 {
                    EntityType.ENDER_DRAGON;
                    //?} else {
                    /*EntityTypes.ENDER_DRAGON;
                    *///?}
            var dragon = type.create(PlaytestLevel.of(player), EntitySpawnReason.COMMAND);
            Playtest.require(dragon != null, "Could not create the flyover dragon");
            dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            dragon.setNoAi(true);
            dragon.snapTo(Vec3.atBottomCenterOf(END.offset(-3, 10, 0)), 0, 0);
            Playtest.require(PlaytestLevel.of(player).addFreshEntity(dragon), "Could not stage the flyover");
        });
        test.awaitClient("Wait for the synchronized astronaut duck to reach its low point", mc -> {
            var dog = dog(mc, dogId[0], AdventureOutfit.ASTRONAUT);
            if (dog == null) return false;
            float time = renderState(mc, dog).dragonDuckTime;
            return time > 8 && time <= 17;
        });
        test.screenshot("end-astronaut-duck");
        test.awaitClient("Confirm the astronaut stands again under the same dragon", mc -> {
            var dog = dog(mc, dogId[0], AdventureOutfit.ASTRONAUT);
            return dog != null && renderState(mc, dog).dragonDuckTime <= 0;
        });
        test.screenshot("end-astronaut-after-flyover");
        portrait(test, dogId, AdventureOutfit.ASTRONAUT, "end-astronaut-pack-and-boots", new Vec3(1.6, 0.65, -1.5));
        restoreCamera(test);
    }

    private static FrenchieRenderState renderState(Minecraft mc, FrenchieEntity dog) {
        var renderer = (FrenchieRenderer) mc.getEntityRenderDispatcher().getRenderer(dog);
        var state = renderer.createRenderState();
        renderer.extractRenderState(dog, state, 0);
        return state;
    }

    static void portrait(Playtest test, int[] dogId, AdventureOutfit outfit, String name, Vec3 offset) {
        var settle = new int[1];
        test.awaitClient("Observe " + outfit + " on the tracked Frenchie", mc -> dog(mc, dogId[0], outfit) != null);
        test.client("Move the camera to the " + name + " angle", mc -> {
            aimAtDog(mc, dogId[0], offset);
            settle[0] = mc.player.tickCount + 5;
        });
        test.awaitClient("Settle the camera for " + name, mc -> {
            aimAtDog(mc, dogId[0], offset);
            return mc.player.tickCount >= settle[0];
        });
        test.screenshot(name, mc -> aimAtDog(mc, dogId[0], offset));
    }

    private static void aimAtDog(Minecraft mc, int id, Vec3 offset) {
        var dog = mc.level.getEntity(id);
        if (dog == null) return;
        var target = dog.position().add(0, 0.3, 0);
        camera(mc, target.add(offset.yRot((float) -Math.toRadians(((FrenchieEntity) dog).yBodyRot))), target);
    }

    static void camera(Minecraft mc, Vec3 eye, Vec3 target) {
        var marker = mc.getCameraEntity() instanceof Marker existing ? existing : new Marker(
                //? if <26.3 {
                EntityType.MARKER,
                //?} else {
                /*EntityTypes.MARKER,
                *///?}
                mc.level);
        Vec3 aim = target.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(aim.y, aim.horizontalDistance()));
        marker.snapTo(eye.subtract(0, marker.getEyeHeight(), 0), yaw, pitch);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        //? if <26.3 {
        mc.options.hideGui = true;
        //?} else {
        /*if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        *///?}
        mc.getToastManager().clear();
        if (mc.getCameraEntity() != marker) mc.setCameraEntity(marker);
    }

    static void restoreCamera(Playtest test) {
        test.client("Restore the owner's normal camera", mc -> mc.setCameraEntity(mc.player));
    }

    static void prepareObserver(ServerPlayer player) {
        PlaytestLevel.of(player).getServer().setDifficulty(Difficulty.PEACEFUL, true);
        player.setGameMode(GameType.CREATIVE);
        FrontpackAttachments.setPack(player, FrontpackData.DEFAULT);
        player.getInventory().clearContent();
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 6000, 0, false, false));
    }

    private static FrenchieEntity dog(ServerPlayer player, int id) {
        var entity = PlaytestLevel.of(player).getEntity(id);
        Playtest.require(entity instanceof FrenchieEntity, "The fixture Frenchie disappeared");
        return (FrenchieEntity) entity;
    }

    private static FrenchieEntity dog(Minecraft mc, int id, AdventureOutfit outfit) {
        return mc.level.getEntity(id) instanceof FrenchieEntity dog && dog.adventureOutfit() == outfit ? dog : null;
    }

    static FrenchieEntity spawn(ServerPlayer player, BlockPos feet) {
        var dog = FrenchieRegistry.FRENCHIE.get().create(PlaytestLevel.of(player), EntitySpawnReason.COMMAND);
        Playtest.require(dog != null, "Could not create a Frenchie");
        dog.setPersistenceRequired();
        dog.tame(player);
        dog.snapTo(Vec3.atBottomCenterOf(feet), 0, 0);
        Playtest.require(PlaytestLevel.of(player).addFreshEntity(dog), "Could not add the Frenchie to the test world");
        return dog;
    }

    static void teleport(ServerPlayer player, ServerLevel level, BlockPos feet) {
        player.teleportTo(level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, Set.of(), 180, 0, true);
    }

    private static void platform(ServerLevel level, BlockPos feet, int radius, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-radius, -1, -radius), feet.offset(radius, -1, radius))) {
            level.setBlockAndUpdate(pos, block.defaultBlockState());
        }
    }
}
