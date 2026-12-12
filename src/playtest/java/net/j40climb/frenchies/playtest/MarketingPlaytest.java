package net.j40climb.frenchies.playtest;

import java.util.Set;
import java.util.function.Consumer;

import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

final class MarketingPlaytest {
    static void steps(Playtest t, int phase) {
        Playtest.require(phase == 1, "Marketing uses one disposable world session");
        captain(t, false);
        play(t);
        astronaut(t);
    }

    static void portraits(Playtest t) {
        t.client("Set a tighter lens for the captain portrait", mc -> mc.options.fov().set(54));
        captain(t, true);
        t.client("Tighten the lens for the End portrait", mc -> mc.options.fov().set(47));
        astronaut(t, true);
    }

    private static void captain(Playtest t, boolean portrait) {
        int[] id = new int[1];
        Consumer<Minecraft> frame = mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                    || !(dog.getVehicle() instanceof AbstractBoat boat)) return;
            Vec3 front = Vec3.directionFromRotation(0, boat.getYRot());
            Vec3 side = new Vec3(front.z, 0, -front.x);
            Vec3 target = dog.position().add(0, 0.48, 0).subtract(front.scale(0.19));
            camera(mc, target.add(front.scale(2.3)).add(side.scale(1.55)).add(0, 0.31, 0), target);
        };
        t.server("Find a calm stretch of water and launch the captain's boat", owner -> {
            var level = owner.level();
            owner.setGameMode(GameType.CREATIVE);
            owner.getInventory().clearContent();
            level.getServer().setWeatherParameters(24000, 0, false, false);
            var clock = level.dimensionType().defaultClock().orElseThrow();
            level.getServer().clockManager().setPaused(clock, true);
            level.getServer().clockManager().setTotalTicks(clock, 1200);
            BlockPos water = findWater(level, owner.blockPosition());
            move(owner, level, Vec3.atBottomCenterOf(water).add(0, 1, 0), 0);
            var boatType =
                    //? if <26.3 {
                    EntityType.OAK_BOAT;
                    //?} else {
                    /*EntityTypes.OAK_BOAT;
                    *///?}
            var boat = boatType.create(level, EntitySpawnReason.COMMAND);
            Playtest.require(boat != null, "Could not create the captain's boat");
            boat.snapTo(Vec3.atBottomCenterOf(water).add(0, 0.9, 0), 0, 0);
            Playtest.require(level.addFreshEntity(boat) && owner.startRiding(boat, true, false),
                    "Could not board the owner");
            id[0] = spawn(owner, boat.position().add(1.4, 0.3, -1.2), 0, 0).getId();
        });
        t.awaitClient("See the owner and orange-jacketed captain together in the boat", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                    || dog.getVehicle() == null || dog.getVehicle() != mc.player.getVehicle()
                    || !dog.hasFlotationVest()) return false;
            frame.accept(mc);
            return true;
        });
        settle(t, 12, frame);
        if (!portrait) t.screenshot("captain-on-the-water", frame);
        t.client("Row forward for the tracking shot", mc -> mc.options.keyUp.setDown(true));
        t.awaitClient("Wait for both paddles to start rowing", mc -> {
            frame.accept(mc);
            return mc.player.getVehicle() instanceof AbstractBoat boat
                    && boat.getPaddleState(0) && boat.getPaddleState(1);
        });
        if (portrait) {
            settle(t, 65, frame);
            t.screenshot("captain-close", frame);
        } else {
            t.clip("captain-rowing", 85, frame);
        }
        t.client("Stop rowing and restore the player camera", mc -> {
            mc.options.keyUp.setDown(false);
            mc.setCameraEntity(mc.player);
        });
        t.server("Come ashore and clear the boat scene", owner -> {
            var boat = owner.getVehicle();
            var captain = owner.level().getEntity(id[0]);
            owner.stopRiding();
            if (boat != null) boat.discard();
            if (captain instanceof FrenchieEntity dog) dog.discard();
        });
    }

    private static BlockPos findWater(ServerLevel level, BlockPos start) {
        for (int radius = 0; radius <= 56; radius += 8) {
            for (int x = -radius; x <= radius; x += 8) {
                for (int z = -radius; z <= radius; z += 8) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                    var p = surface(level, start.getX() + x, start.getZ() + z).below();
                    if (!level.getBlockState(p).is(Blocks.WATER)) continue;
                    boolean clear = true;
                    for (int ahead = -5; ahead <= 30 && clear; ahead += 2) {
                        for (int side = -3; side <= 3; side += 3) {
                            var water = p.offset(side, 0, ahead);
                            if (!level.getBlockState(water).is(Blocks.WATER)
                                    || !level.getBlockState(water.above()).isAir()) clear = false;
                        }
                    }
                    if (clear) return p;
                }
            }
        }

        // A small curved pond gives the flat legacy fixture a usable shoreline.
        var pond = surface(level, start.getX(), start.getZ()).below().south(12);
        for (int z = -11; z <= 38; z++) {
            int halfWidth = 7 + (int) Math.round(2.8 * Math.cos(z * 0.23));
            for (int x = -halfWidth; x <= halfWidth; x++) {
                var p = pond.offset(x, 0, z);
                level.setBlockAndUpdate(p.below(), Blocks.CLAY.defaultBlockState());
                level.setBlockAndUpdate(p, Blocks.WATER.defaultBlockState());
                for (int h = 1; h <= 3; h++) level.setBlockAndUpdate(p.above(h), Blocks.AIR.defaultBlockState());
            }
            if (z % 7 == 0) {
                tree(level, pond.offset(halfWidth + 2, 1, z), 4 + Math.floorMod(z, 3));
                tree(level, pond.offset(-halfWidth - 3, 1, z + 3), 4);
            }
        }
        return pond;
    }

    private static void tree(ServerLevel level, BlockPos base, int height) {
        for (var p : BlockPos.betweenClosed(base.offset(-2, height - 2, -2), base.offset(2, height, 2))) {
            if (Math.abs(p.getX() - base.getX()) + Math.abs(p.getZ() - base.getZ()) <= 3
                    && level.getBlockState(p).isAir()) {
                level.setBlockAndUpdate(p, Blocks.OAK_LEAVES.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
            }
        }
        for (int y = 0; y < height; y++) level.setBlockAndUpdate(base.above(y), Blocks.OAK_LOG.defaultBlockState());
    }

    private static void play(Playtest t) {
        int[] id = new int[1];
        Vec3[] ground = new Vec3[1];
        int[] timer = new int[1];
        t.server("Set up a grassy play clearing beside the water", owner -> {
            var level = owner.level();
            ground[0] = clearing(level, owner.blockPosition());
            move(owner, level, ground[0], 0);
            id[0] = spawn(owner, ground[0].add(0, 0, 2.25), 180, 1).getId();
        });
        Consumer<Minecraft> toyCamera = mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return;
            Vec3 target = mc.player.position().lerp(dog.position(), 0.65).add(0, 0.62, 0);
            camera(mc, mc.player.position().add(3.2, 1.60, 2.95), target);
        };
        t.awaitClient("Track the dog in the play clearing", mc -> {
            toyCamera.accept(mc);
            return mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.onGround();
        });
        settle(t, 8, toyCamera);
        t.server("Show the dog the squeaky toy", owner ->
                owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get())));
        t.awaitClient("Observe the start of squeaky-toy anticipation", mc -> {
            toyCamera.accept(mc);
            return mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.playPose().isFetchAnticipation();
        });
        boolean[] sawRear = new boolean[1];
        t.clip("squeaky-toy-anticipation", 145, mc -> {
            toyCamera.accept(mc);
            if (mc.level.getEntity(id[0]) instanceof FrenchieEntity dog
                    && dog.playPose().name().equals("FETCH_REAR")) sawRear[0] = true;
        });
        t.client("Verify the Frenchie reared up during the toy clip", mc ->
                Playtest.require(sawRear[0], "The squeaky-toy clip missed the rear-up pose"));
        t.server("Put away the toy and bring a Frenchie over for a belly rub", owner -> {
            owner.getInventory().clearContent();
            dog(owner, id[0]).discard();
            move(owner, owner.level(), ground[0], 0);
            id[0] = spawn(owner, ground[0].add(0.3, 0, 1.25), 0, 0).getId();
        });
        Consumer<Minecraft> bellyCamera = mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return;
            Vec3 target = dog.position().add(0, 0.34, -0.18);
            camera(mc, target.add(1.72, 0.9, 1.2), target);
        };
        t.awaitClient("Crouch beside the Frenchie until it rolls over", mc -> {
            bellyCamera.accept(mc);
            mc.options.keyShift.setDown(true);
            return mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.bellyStage() == 2;
        });
        t.client("Stand before rubbing the Frenchie's belly", mc -> mc.options.keyShift.setDown(false));
        boolean[] sawKick = new boolean[1];
        t.clip("belly-rub-kicks", 52, mc -> {
            bellyCamera.accept(mc);
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return;
            sawKick[0] |= dog.bellyStage() == 3;
            if (++timer[0] == 8 || timer[0] == 20 || timer[0] == 32) {
                mc.gameMode.interact(mc.player, dog,
                        new EntityHitResult(dog, dog.getBoundingBox().getCenter()), InteractionHand.MAIN_HAND);
            }
        });
        t.client("Verify the belly-rub kick played and restore the camera", mc -> {
            Playtest.require(sawKick[0], "The belly-rub clip missed the kicking pose");
            mc.setCameraEntity(mc.player);
        });
        t.server("Remove the play-scene Frenchie", owner -> dog(owner, id[0]).discard());
    }

    private static Vec3 clearing(ServerLevel level, BlockPos near) {
        for (int ring = 4; ring <= 64; ring += 4) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    var p = surface(level, near.getX() + dx * ring, near.getZ() + dz * ring);
                    boolean usable = true;
                    for (int x = -3; x <= 3 && usable; x++) {
                        for (int z = -3; z <= 3; z++) {
                            var floor = p.offset(x, -1, z);
                            if (!level.getBlockState(floor).is(Blocks.GRASS_BLOCK)
                                    || !level.getBlockState(floor.above(2)).isAir()) usable = false;
                        }
                    }
                    if (usable) return Vec3.atBottomCenterOf(p);
                }
            }
        }
        var p = surface(level, near.getX() + 12, near.getZ());
        for (var pos : BlockPos.betweenClosed(p.offset(-4, -1, -4), p.offset(4, 3, 4))) {
            var material = pos.getY() < p.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR;
            level.setBlockAndUpdate(pos, material.defaultBlockState());
        }
        return Vec3.atBottomCenterOf(p);
    }

    static void astronaut(Playtest t) {
        astronaut(t, false);
    }

    private static void astronaut(Playtest t, boolean portrait) {
        int[] id = new int[1];
        int[] timer = new int[1];
        boolean[] sawDuck = new boolean[1];
        t.server("Travel to the End island beside the obsidian towers", owner -> {
            var end = owner.level().getServer().getLevel(Level.END);
            Playtest.require(end != null, "Missing the End dimension");
            owner.setGameMode(GameType.CREATIVE);
            end.getChunkAt(new BlockPos(25, 64, 26));
            var feet = surface(end, 25, 26);
            Playtest.require(feet.getY() > 35 && end.getBlockState(feet.below()).is(Blocks.END_STONE),
                    "Expected solid island terrain beneath the astronaut");
            move(owner, end, Vec3.atBottomCenterOf(feet).add(4, 0, 2), -35);
            owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false));
            var dog = spawn(owner, Vec3.atBottomCenterOf(feet), -35, 0);
            dog.setNoAi(true);
            dog.setOnGround(true);
            id[0] = dog.getId();
        });
        Consumer<Minecraft> frame = mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return;
            Vec3 target = dog.position().add(0, 0.4, 0);
            camera(mc, target.add(0.45, 0.4, 2.20), target);
        };
        t.awaitClient("See the white astronaut outfit in the End", mc -> {
            if (mc.level.dimension() != Level.END || !(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                    || dog.adventureOutfit() != AdventureOutfit.ASTRONAUT) return false;
            frame.accept(mc);
            return true;
        });
        settle(t, 24, frame);
        t.screenshot(portrait ? "astronaut-close" : "astronaut-on-the-end-island", frame);
        if (portrait) return;
        t.clip("astronaut-ducks", 57, mc -> {
            frame.accept(mc);
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return;
            sawDuck[0] |= dog.dragonDuckTime(0) > 4;
            if (++timer[0] == 8) {
                var server = mc.getSingleplayerServer();
                var ownerId = mc.player.getUUID();
                server.execute(() -> flyover(server.getPlayerList().getPlayer(ownerId), id[0]));
            }
        });
        t.client("Verify the astronaut duck played", mc ->
                Playtest.require(sawDuck[0], "The astronaut clip missed the dragon duck"));
    }

    private static void flyover(ServerPlayer owner, int dogId) {
        var type =
                //? if <26.3 {
                EntityType.ENDER_DRAGON;
                //?} else {
                /*EntityTypes.ENDER_DRAGON;
                *///?}
        var dragon = type.create(owner.level(), EntitySpawnReason.COMMAND);
        Playtest.require(dragon != null, "Could not create the flyover dragon");
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        dragon.setNoAi(true);
        var dog = dog(owner, dogId);
        dog.setOnGround(true);
        dragon.snapTo(dog.position().add(-3, 10, 0), 0, 0);
        Playtest.require(owner.level().addFreshEntity(dragon), "Could not stage the flyover");
    }

    private static void settle(Playtest t, int ticks, Consumer<Minecraft> frame) {
        int[] ready = new int[1];
        t.client("Set the portrait camera", mc -> {
            frame.accept(mc);
            ready[0] = mc.player.tickCount + ticks;
        });
        t.awaitClient("Let chunks and lighting settle around the camera", mc -> {
            frame.accept(mc);
            return mc.player.tickCount >= ready[0];
        });
    }

    private static void camera(Minecraft mc, Vec3 eye, Vec3 target) {
        var marker = mc.getCameraEntity() instanceof Marker existing && existing.level() == mc.level ? existing : new Marker(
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

    private static BlockPos surface(ServerLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    private static void move(ServerPlayer owner, ServerLevel level, Vec3 pos, float yaw) {
        owner.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), yaw, 0, true);
    }

    private static FrenchieEntity dog(ServerPlayer owner, int id) {
        var entity = owner.level().getEntity(id);
        Playtest.require(entity instanceof FrenchieEntity, "The scene Frenchie disappeared");
        return (FrenchieEntity) entity;
    }

    private static FrenchieEntity spawn(ServerPlayer owner, Vec3 pos, float yaw, int variant) {
        var dog = FrenchieRegistry.FRENCHIE.get().create(owner.level(), EntitySpawnReason.COMMAND);
        Playtest.require(dog != null, "Could not create a Frenchie");
        dog.setPersistenceRequired();
        dog.tame(owner);
        dog.snapTo(pos, yaw, 0);
        dog.setYBodyRot(yaw);
        dog.setYHeadRot(yaw);
        Playtest.require(owner.level().addFreshEntity(dog), "Could not add the scene Frenchie");
        owner.level().getServer().getCommands().performPrefixedCommand(
                owner.level().getServer().createCommandSourceStack().withLevel(owner.level()).withSuppressedOutput(),
                "data merge entity " + dog.getStringUUID() + " {Variant:" + variant + "}");
        return dog;
    }

    private MarketingPlaytest() {}
}
