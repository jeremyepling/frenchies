package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpack;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderState;
import net.j40climb.frenchies.common.entity.frenchie.client.FrenchieRenderer;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
//? if >=26.3 {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

public final class OutfitReviewPlaytest {
    private static final BlockPos FEET = new BlockPos(0, 235, 0);
    private static final Vec3 TARGET = Vec3.atBottomCenterOf(FEET).add(0, 0.40, 0);
    private static final BlockPos SCARF_FEET = new BlockPos(0, 300, 0);
    private static final View FRONT = new View("front", 0, 0);
    private static final View FRONT_QUARTER = new View("front-quarter", 42, 0.27);
    private static final View HIGH_FRONT_QUARTER = new View("high-front-quarter", 42, 0.70);
    private static final Set<String> HIGH_FRONT_QUARTER_LOOKS = Set.of(
            "captain-vest", "mining", "aviator", "explorer", "scuba", "pirate", "courier",
            "astronaut", "astronaut-bagged", "engineer", "nether");
    private static final View SIDE = new View("side", 90, 0);
    private static final View[] VIEWS = {
            FRONT,
            FRONT_QUARTER,
            SIDE,
            new View("rear-quarter", 140, 0.27),
            new View("opposite-rear-quarter", -140, 0.27)
    };
    private static final View[] SCARF_VIEWS = {
            FRONT,
            SIDE,
            new View("top", 0, 1.28),
            new View("bottom", 0, -1.28),
            new View("low-front", 0, -0.33, 1.05)
    };
    private static final Look AVIATOR = new Look("aviator", AdventureOutfit.AVIATOR);
    private static final Look WINTER = new Look("winter", AdventureOutfit.WINTER);
    private static final Look WINTER_EXPLORER = new Look("winter-explorer", AdventureOutfit.WINTER,
            ExplorerOutfit.EXPLORER, false, false, false);
    private static final Look WINTER_PIRATE = new Look("winter-pirate", AdventureOutfit.WINTER,
            ExplorerOutfit.PIRATE, false, false, false);
    private static final Look WINTER_ENGINEER = new Look("winter-engineer", AdventureOutfit.WINTER,
            ExplorerOutfit.NONE, true, false, false);
    private static final Look WINTER_COURIER = new Look("winter-courier", AdventureOutfit.WINTER);
    private static final Look[] SCARF_LOOKS = {
            WINTER, AVIATOR, WINTER_EXPLORER, WINTER_PIRATE, WINTER_ENGINEER, WINTER_COURIER
    };
    private static final Look[] LOOKS = {
            new Look("bare", AdventureOutfit.NONE),
            new Look("engineer", AdventureOutfit.NONE, ExplorerOutfit.NONE, true, false, false),
            AVIATOR,
            new Look("nether", AdventureOutfit.NETHER),
            new Look("captain-vest", AdventureOutfit.CAPTAIN, ExplorerOutfit.NONE, false, true, false),
            new Look("mining", AdventureOutfit.MINING),
            new Look("pirate", AdventureOutfit.NONE, ExplorerOutfit.PIRATE, false, false, false),
            new Look("explorer", AdventureOutfit.NONE, ExplorerOutfit.EXPLORER, false, false, false),
            WINTER,
            WINTER_EXPLORER,
            new Look("scuba", AdventureOutfit.SCUBA),
            new Look("astronaut", AdventureOutfit.ASTRONAUT),
            new Look("saddlebags", AdventureOutfit.NONE, ExplorerOutfit.NONE, false, false, true)
    };
    private static final Look COURIER = new Look("courier", AdventureOutfit.NONE);
    private static final Look COURIER_ON_ROUTE = new Look("courier-map-route",
            AdventureOutfit.NONE, ExplorerOutfit.EXPLORER, false, false, false);
    private static final Look CAPTAIN_ON_ROUTE = new Look("captain-map-route",
            AdventureOutfit.CAPTAIN, ExplorerOutfit.PIRATE, false, true, false);
    private static final Look SCUBA_ON_ROUTE = new Look("scuba-map-route",
            AdventureOutfit.SCUBA, ExplorerOutfit.EXPLORER, false, false, false);
    private static final Look ASTRONAUT_ON_ROUTE = new Look("astronaut-map-route",
            AdventureOutfit.ASTRONAUT, ExplorerOutfit.EXPLORER, false, false, false);
    private static DogBackpack.Colors bagColors;
    private static int portraitDog = -1;
    private static int floatingRouteDog = -1;
    private static Look portraitLook;
    private static float portraitHeadYaw;
    private static float portraitHeadPitch;

    static void scarves(Playtest test) {
        int[] id = new int[1];
        Vec3 feet = Vec3.atBottomCenterOf(SCARF_FEET);
        Vec3 target = feet.add(0, 0.40, 0);
        test.server("Stage a standing Frenchie with open space beneath the scarf", player -> {
            var level = PlaytestLevel.of(player).getServer().overworld();
            level.setBlockAndUpdate(SCARF_FEET.offset(5, -1, 5), Blocks.SMOOTH_STONE.defaultBlockState());
            player.teleportTo(level, 5.5, SCARF_FEET.getY(), 5.5, Set.of(), 180, 0, true);
            player.setGameMode(GameType.CREATIVE);
            level.getServer().setWeatherParameters(6000, 0, false, false);
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack().withLevel(level), "time set noon");
            for (BlockPos pos : BlockPos.betweenClosed(SCARF_FEET.offset(-2, -2, -2), SCARF_FEET.offset(2, 2, 2))) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            var dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.COMMAND);
            Playtest.require(dog != null, "Could not create the scarf portrait Frenchie");
            dog.setAge(0);
            dog.setNoAi(true);
            dog.setNoGravity(true);
            dog.setPersistenceRequired();
            dog.snapTo(feet, 0, 0);
            Playtest.require(level.addFreshEntity(dog), "Could not place the scarf portrait Frenchie");
            id[0] = dog.getId();
        });
        for (var coat : FrenchieVariant.values()) {
            String coatName = coat.name().toLowerCase(Locale.ROOT);
            test.server("Set the scarf dog's coat to " + coatName, player -> {
                var dog = (FrenchieEntity) PlaytestLevel.of(player).getEntity(id[0]);
                Playtest.require(dog != null, "The scarf portrait Frenchie disappeared");
                dog.setVariant(coat);
            });
            test.awaitClient("Track the " + coatName + " scarf portrait Frenchie", mc ->
                    mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.getVariant() == coat);
            for (var look : SCARF_LOOKS) {
                captureScarfPose(test, id, feet, target, coatName, look, "head-up", -30F);
                captureScarfPose(test, id, feet, target, coatName, look, "head-down", 35F);
            }
        }
        test.client("Clear the scarf portrait state", mc -> {
            if (mc.level.getEntity(id[0]) instanceof FrenchieEntity dog) dog.syncParcel(ItemStack.EMPTY);
            portraitDog = -1;
            portraitLook = null;
            portraitHeadPitch = 0;
            mc.setCameraEntity(mc.player);
        });
    }

    private static void captureScarfPose(Playtest test, int[] id, Vec3 feet, Vec3 target, String coat,
                                         Look look, String pose, float pitch) {
        String portrait = coat + "-" + look.name + "-" + pose;
        test.client("Stage scarf portrait " + portrait, mc -> {
            var dog = (FrenchieEntity) mc.level.getEntity(id[0]);
            Playtest.require(dog != null && dog.position().distanceToSqr(feet) < 0.01,
                    "The scarf portrait Frenchie moved out of frame");
            portraitDog = id[0];
            portraitLook = look;
            portraitHeadYaw = 0;
            portraitHeadPitch = pitch;
            boolean courier = look == WINTER_COURIER;
            dog.syncParcel(courier ? CourierParcel.parcel() : ItemStack.EMPTY);
            var renderer = (FrenchieRenderer) mc.getEntityRenderDispatcher().getRenderer(dog);
            var state = renderer.createRenderState();
            renderer.extractRenderState(dog, state, 0);
            Playtest.require(state.outfit == look.outfit && state.explorerOutfit == look.map && !state.isSitting
                            && state.logisticsAssigned == look.engineer && state.carryingParcel == courier,
                    "The renderer did not receive the standing scarf outfit for " + portrait);
            var model = renderer.getModel();
            model.setupAnim(state);
            var head = model.root().getChild("root").getChild("body").getChild("head");
            Playtest.require(Math.abs(head.xRot - Math.toRadians(pitch)) < 0.01,
                    "The outfit model did not apply the requested head tilt for " + portrait);
        });
        for (View view : SCARF_VIEWS) {
            test.client("Frame the " + view.name + " scarf portrait", mc ->
                    AdventureOutfitPlaytest.camera(mc, target.add(view.offset()), target));
            test.settleFrames(4);
            test.screenshot("scarf-review-" + portrait + "-" + view.name);
        }
    }

    static void steps(Playtest test) {
        int[] id = new int[1];
        test.server("Stage one standing fawn Frenchie on a dry noon platform", player -> {
            var level = PlaytestLevel.of(player).getServer().overworld();
            player.teleportTo(level, 5.5, FEET.getY(), 5.5, Set.of(), 180, 0, true);
            player.setGameMode(GameType.CREATIVE);
            player.getInventory().clearContent();
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1800, 0, false, false));
            level.getServer().setWeatherParameters(6000, 0, false, false);
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack().withLevel(level), "time set noon");
            for (BlockPos floor : BlockPos.betweenClosed(FEET.offset(-8, -1, -8), FEET.offset(8, -1, 8))) {
                level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
            }
            var dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.COMMAND);
            Playtest.require(dog != null, "Could not create the portrait Frenchie");
            dog.setAge(0);
            dog.setVariant(FrenchieVariant.FAWN);
            dog.setNoAi(true);
            dog.setPersistenceRequired();
            dog.snapTo(Vec3.atBottomCenterOf(FEET), 0, 0);
            Playtest.require(level.addFreshEntity(dog), "Could not place the portrait Frenchie");
            id[0] = dog.getId();
        });
        test.awaitClient("Track the fawn Frenchie", mc ->
                mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.getVariant() == FrenchieVariant.FAWN);
        test.client("Resolve the leather saddlebag colors after joining", mc ->
                bagColors = DogBackpack.colors(new ItemStack(Items.LEATHER)));
        for (Look look : LOOKS) {
            capture(test, id, look, VIEWS);
        }
        for (Look look : LOOKS) {
            if (look == LOOKS[0] || look.engineer || look.bags || look.outfit == AdventureOutfit.MINING
                    || look.outfit == AdventureOutfit.WINTER && look.map != ExplorerOutfit.NONE) continue;
            capture(test, id, look.withBags(), VIEWS);
        }
        capture(test, id, CAPTAIN_ON_ROUTE, FRONT_QUARTER, SIDE);
        capture(test, id, SCUBA_ON_ROUTE, FRONT_QUARTER, SIDE);
        capture(test, id, ASTRONAUT_ON_ROUTE, FRONT_QUARTER, SIDE);
        capture(test, id, COURIER, VIEWS);
        capture(test, id, COURIER_ON_ROUTE, SIDE);
        test.awaitClient("Compare the actual bundle, the active route, and the free-mouth Captain",
                mc -> verifyMouthPortraits(mc.gameDirectory.toPath().resolve("screenshots")));
        test.client("Restore the observer camera and clear the portrait state", mc -> {
            if (mc.level.getEntity(id[0]) instanceof FrenchieEntity dog) dog.syncParcel(ItemStack.EMPTY);
            portraitDog = -1;
            portraitLook = null;
            mc.setCameraEntity(mc.player);
        });
        //? if >=26.3 {
        /*captureFloatingCaptain(test, id);
        *///?}
    }

    private static boolean verifyMouthPortraits(Path screenshots) {
        try {
            var bare = sidePortrait(screenshots, "bare");
            var gift = sidePortrait(screenshots, "courier");
            var routedGift = sidePortrait(screenshots, "courier-map-route");
            var captain = sidePortrait(screenshots, "captain-vest");
            var routedCaptain = sidePortrait(screenshots, "captain-map-route");
            if (bare == null || gift == null || routedGift == null || captain == null || routedCaptain == null) return false;
            int areaScale = gift.getHeight() * gift.getHeight();
            int giftPixels = mouthDifference(bare, gift);
            int routePixels = mouthDifference(gift, routedGift);
            int captainMapPixels = mouthDifference(captain, routedCaptain);
            Playtest.require(giftPixels > areaScale / 1000, "The filled bundle was missing from the mouth: " + giftPixels);
            Playtest.require(routePixels < areaScale / 3500,
                    "The map route changed the rendered bundle or added a mouth map: " + routePixels);
            Playtest.require(captainMapPixels > areaScale / 1200,
                    "The active route did not put a map in the Captain's free mouth: " + captainMapPixels);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static BufferedImage sidePortrait(Path screenshots, String name) throws IOException {
        return ImageIO.read(screenshots.resolve("outfit-review-" + name + "-side.png").toFile());
    }

    private static int mouthDifference(BufferedImage base, BufferedImage image) {
        int h = base.getHeight(), center = base.getWidth() / 2, changed = 0;
        // At the matched profile angle the muzzle projects left of the dog's center.
        for (int y = h * 48 / 100; y < h * 64 / 100; y++) {
            for (int x = center - h * 32 / 100; x < center - h * 24 / 100; x++) {
                int a = base.getRGB(x, y), b = image.getRGB(x, y);
                int difference = Math.abs((a >> 16 & 255) - (b >> 16 & 255))
                        + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
                if (difference > 35) changed++;
            }
        }
        return changed;
    }

    private static void capture(Playtest test, int[] id, Look look, View... views) {
        test.awaitClient("Select the visual outfit " + look.name, mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            portraitDog = id[0];
            portraitLook = look;
            portraitHeadYaw = 0;
            if (look == COURIER || look == COURIER_ON_ROUTE) {
                var gift = CourierParcel.parcel();
                dog.syncParcel(gift);
                var renderer = (FrenchieRenderer) mc.getEntityRenderDispatcher().getRenderer(dog);
                var state = renderer.createRenderState();
                renderer.extractRenderState(dog, state, 0);
                Playtest.require(state.carryingParcel && ItemStack.matches(dog.getMouthItem(), gift)
                                && !state.mouthItem.isEmpty(),
                        "The production mouth layer did not receive the filled bundle");
                Playtest.require(state.explorerOutfit == look.map, "The courier portrait lost its intended map route state");
            } else if (look.map != ExplorerOutfit.NONE) {
                Playtest.require(dog.getMouthItem().isEmpty(), "The route portrait needs a free mouth for the map roll");
            }
            return true;
        });
        for (View view : views) {
            captureView(test, look, view, look == LOOKS[0] && view == VIEWS[0] ? 12 : 3);
        }
        if (HIGH_FRONT_QUARTER_LOOKS.contains(look.name)) {
            captureView(test, look, HIGH_FRONT_QUARTER, 3);
        }
        if (look.outfit == AdventureOutfit.SCUBA && look.map == ExplorerOutfit.NONE && !look.bags) {
            test.client("Turn the scuba dog's head toward the quarter camera", mc -> {
                portraitHeadYaw = -25;
                AdventureOutfitPlaytest.camera(mc, TARGET.add(FRONT_QUARTER.offset()), TARGET);
            });
            test.settleFrames(3);
            test.screenshot("outfit-review-scuba-head-turn-front-quarter");
        }
    }

    private static void captureView(Playtest test, Look look, View view, int settleFrames) {
        test.client("Set the " + view.name + " camera for " + look.name,
                mc -> AdventureOutfitPlaytest.camera(mc, TARGET.add(view.offset()), TARGET));
        test.settleFrames(settleFrames);
        test.screenshot("outfit-review-" + look.name + "-" + view.name);
    }

    //? if >=26.3 {
    /*private static void captureFloatingCaptain(Playtest test, int[] id) {
        var berth = FEET.east(6);
        test.server("Float an oak boat in a still basin and board the fawn Frenchie", player -> {
            var level = PlaytestLevel.of(player);
            for (BlockPos position : BlockPos.betweenClosed(berth.offset(-2, 0, -2), berth.offset(2, 0, 2))) {
                boolean rim = Math.abs(position.getX() - berth.getX()) == 2 || Math.abs(position.getZ() - berth.getZ()) == 2;
                level.setBlockAndUpdate(position, (rim ? Blocks.SMOOTH_STONE : Blocks.WATER).defaultBlockState());
            }
            var boat = EntityTypes.OAK_BOAT.create(level, EntitySpawnReason.COMMAND);
            Playtest.require(boat != null, "Could not create the captain's boat");
            var dock = Vec3.atBottomCenterOf(berth);
            boat.snapTo(dock.add(0, 0.6, 0), 0, 0);
            Playtest.require(level.addFreshEntity(boat), "Could not place the captain's boat");
            var dog = (FrenchieEntity) level.getEntity(id[0]);
            dog.snapTo(dock.add(0, 1, 0), 0, 0);
            Playtest.require(dog.startRiding(boat, true, false), "The portrait Frenchie could not board the boat");
        });
        test.awaitClient("See the real floating Captain and vest before the close-up", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                    || !dog.isPassenger() || !dog.hasFlotationVest() || dog.adventureOutfit() != AdventureOutfit.CAPTAIN) return false;
            frameFloatingCaptain(mc, dog);
            return true;
        });
        test.settleFrames(12);
        test.screenshot("outfit-review-captain-floating-boat-front-quarter", mc -> {
            var dog = (FrenchieEntity) mc.level.getEntity(id[0]);
            verifyFloatingCaptain(mc, dog, ExplorerOutfit.NONE);
            frameFloatingCaptain(mc, dog);
        });
        test.client("Add a route map without changing the real seated Captain pose", mc -> {
            floatingRouteDog = id[0];
            frameFloatingCaptain(mc, (FrenchieEntity) mc.level.getEntity(id[0]));
        });
        test.settleFrames(6);
        test.screenshot("outfit-review-captain-floating-boat-map-route-front-quarter", mc -> {
            var dog = (FrenchieEntity) mc.level.getEntity(id[0]);
            verifyFloatingCaptain(mc, dog, ExplorerOutfit.EXPLORER);
            frameFloatingCaptain(mc, dog);
        });
        test.client("Restore the observer camera after the boat portraits", mc -> {
            floatingRouteDog = -1;
            mc.setCameraEntity(mc.player);
        });
    }

    private static void verifyFloatingCaptain(net.minecraft.client.Minecraft mc, FrenchieEntity dog, ExplorerOutfit route) {
        Playtest.require(dog.isPassenger() && dog.hasFlotationVest() && dog.adventureOutfit() == AdventureOutfit.CAPTAIN,
                "The Captain left the floating boat before the close-up");
        var renderer = (FrenchieRenderer) mc.getEntityRenderDispatcher().getRenderer(dog);
        var state = renderer.createRenderState();
        renderer.extractRenderState(dog, state, 0);
        Playtest.require(state.captain && state.explorerOutfit == route && state.mouthItem.isEmpty(),
                "Expected a seated Captain with a free mouth and route " + route);
        var model = renderer.getModel();
        model.setupAnim(state);
        var tongue = model.root().getChild("root").getChild("body").getChild("head").getChild("tongue");
        Playtest.require(tongue.visible == (route == ExplorerOutfit.NONE),
                "The seated Captain's tongue did not match route " + route);
    }

    private static void frameFloatingCaptain(net.minecraft.client.Minecraft mc, FrenchieEntity dog) {
        Vec3 target = dog.position().add(0, 0.32, 0);
        AdventureOutfitPlaytest.camera(mc, target.add(1.07, 0.47, 1.18), target);
    }
    *///?}

    public static void applyPortraitPose(FrenchieEntity dog, FrenchieRenderState state) {
        if (dog.getId() == floatingRouteDog) {
            state.explorerOutfit = ExplorerOutfit.EXPLORER;
            return;
        }
        var look = portraitLook;
        if (look == null || dog.getId() != portraitDog) return;
        state.outfit = look.outfit;
        state.explorerOutfit = look.map;
        state.logisticsAssigned = look.engineer;
        state.hasVest = look.vest;
        state.hasBackpack = look.bags;
        if (look.bags) {
            state.bagColor = bagColors.main();
            state.flapColor = bagColors.accent();
        }
        state.captain = false;
        state.adventureFlying = false;
        state.fanAngle = 0;
        state.dragonDuckTime = 0;
        state.bodyRot = 0;
        state.xRot = portraitHeadPitch;
        state.yRot = portraitHeadYaw;
        state.walkAnimationSpeed = 0;
        state.idleAnimationState.stop();
    }

    private record Look(String name, AdventureOutfit outfit, ExplorerOutfit map, boolean engineer, boolean vest, boolean bags) {
        private Look(String name, AdventureOutfit outfit) {
            this(name, outfit, ExplorerOutfit.NONE, false, false, false);
        }
        private Look withBags() {
            return new Look(name + "-bagged", outfit, map, engineer, vest, true);
        }
    }

    private record View(String name, double degrees, double rise, double distance) {
        private View(String name, double degrees, double rise) {
            this(name, degrees, rise, 1.30);
        }

        private Vec3 offset() {
            double yaw = Math.toRadians(degrees);
            double radius = Math.sqrt(distance * distance - rise * rise);
            return new Vec3(radius * Math.sin(yaw), rise, radius * Math.cos(yaw));
        }
    }
}
