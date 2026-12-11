package net.j40climb.frenchies.playtest;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.compat.create.ExerciseWheelEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.test.ExerciseWheelGameTests;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

final class ExerciseWheelPlaytest {
    private static final BlockPos WHEEL = new BlockPos(112, 201, 112);
    private static final String DOG_NAME = "Pip";
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final String DOG_FILE = "exercise-wheel-dog.txt";

    static void steps(Playtest t, int phase) {
        var dogId = new UUID[1];
        var captureTick = new int[1];
        if (phase == 1) {
            t.server("Build an isolated spruce and brass workshop with the native Create shaft", p -> dogId[0] = scene(p));
            t.client("Record the dog's original UUID for an independent client restart", mc -> writeDog(mc, dogId[0]));
            t.awaitClient("Track the dog, wheel and whistle at the front of the workshop", mc -> {
                look(mc, Vec3.atCenterOf(WHEEL));
                return mc.player.getMainHandItem().is(FrenchieRegistry.FRENCHIE_WHISTLE.get())
                        && mc.level.getBlockEntity(WHEEL) instanceof ExerciseWheelEntity
                        && mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(WHEEL);
            });
            t.client("Assign Pip by using the whistle on the wheel", ExerciseWheelPlaytest::useWheel);
            t.awaitServer("Verify Pip is running and sends eight RPM to the Create shaft", p -> running(p, dogId[0]));
            t.client("Allow the workshop and wheel to finish rendering", mc -> captureTick[0] = mc.player.tickCount + 35);
            t.awaitClient("Show the native goggles overlay while targeting the wheel", mc -> {
                look(mc, Vec3.atCenterOf(WHEEL));
                if (mc.player.tickCount < captureTick[0]
                        || !(mc.level.getBlockEntity(WHEEL) instanceof ExerciseWheelEntity wheel)
                        || wheel.getSpeed() != 8
                        || !(mc.hitResult instanceof BlockHitResult hit) || !hit.getBlockPos().equals(WHEEL)) return false;
                var tooltip = new ArrayList<Component>();
                return wheel.addToGoggleTooltip(tooltip, false)
                        && tooltip.stream().anyMatch(line -> line.getString().contains(DOG_NAME));
            });
            t.screenshot("exercise-wheel-create-goggles", mc -> mc.gui.toastManager().clear());
            t.server("Remove the goggles and move the camera to the open side of the wheel", p -> {
                p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                p.setItemInHand(HAND, ItemStack.EMPTY);
                camera(p, 2.6, -2.7);
            });
            t.client("Allow the native overlay to fade", mc -> captureTick[0] = mc.player.tickCount + 15);
            t.awaitClient("Frame Pip's run through the open side", mc -> {
                look(mc, Vec3.atCenterOf(WHEEL));
                if (mc.player.getX() < WHEEL.getX() + 2 || mc.player.tickCount < captureTick[0]
                        || !mc.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return false;
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                return true;
            });
            for (int i = 1; i <= 8; i++) {
                t.screenshot(String.format(Locale.ROOT, "exercise-wheel-running-%02d", i));
            }
            t.awaitServer("Leave the same dog running for the normal save and shutdown", p -> running(p, dogId[0]));
        } else {
            t.client("Read the original UUID from the previous process", mc -> dogId[0] = readDog(mc));
            t.awaitServer("The reopened save restores the original dog, reciprocal wheel link and 8 RPM shaft",
                    p -> running(p, dogId[0]));
            t.server("Stand within reach of the wheel with an empty hand", p -> {
                camera(p, 0, -2.7);
                p.setItemInHand(HAND, ItemStack.EMPTY);
            });
            t.awaitClient("Target the reopened wheel for release", mc -> {
                look(mc, Vec3.atCenterOf(WHEEL));
                return mc.player.getMainHandItem().isEmpty() && mc.hitResult instanceof BlockHitResult hit
                        && hit.getBlockPos().equals(WHEEL);
            });
            t.client("Release Pip through the normal empty-hand interaction", ExerciseWheelPlaytest::useWheel);
            t.awaitServer("The original dog is free and the wheel and native shaft stopped", p -> {
                var dog = p.level().getEntity(dogId[0]);
                return dog instanceof FrenchieEntity frenchie && frenchie.isOwnedBy(p)
                        && frenchie.exerciseWheel() == null && !frenchie.runningOnWheel()
                        && p.level().getBlockEntity(WHEEL) instanceof ExerciseWheelEntity wheel
                        && !wheel.hasRunner(dogId[0]) && wheel.getGeneratedSpeed() == 0 && shaftSpeed(p) == 0;
            });
            t.client("Allow the reopened workshop to finish rendering", mc -> captureTick[0] = mc.player.tickCount + 25);
            t.awaitClient("Wait for the release view to settle", mc -> mc.player.tickCount >= captureTick[0]);
            t.screenshot("exercise-wheel-reopened-and-released");
        }
    }

    private static UUID scene(ServerPlayer p) {
        var level = p.level().getServer().overworld();
        p.teleportTo(level, 112.5, 201, 109.8, Set.of(), 0, 0, true);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        level.getServer().setWeatherParameters(6000, 0, false, false);
        var clock = level.dimensionType().defaultClock().orElseThrow();
        Playtest.require(level.getServer().clockManager().moveToTimeMarker(clock, ClockTimeMarkers.NOON)
                != ServerClockManager.MoveResult.NO_TIME_MARKER_FOUND, "Overworld has no noon marker");
        for (var pos : BlockPos.betweenClosed(WHEEL.offset(-4, -1, -5), WHEEL.offset(4, 4, 5))) {
            var block = pos.getY() == WHEEL.getY() - 1 ? Blocks.SPRUCE_PLANKS : Blocks.AIR;
            level.setBlockAndUpdate(pos, block.defaultBlockState());
        }
        for (var pos : BlockPos.betweenClosed(WHEEL.offset(-4, 0, 4), WHEEL.offset(4, 3, 4))) {
            level.setBlockAndUpdate(pos, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
        }
        for (int x : new int[]{-3, 3}) {
            level.setBlockAndUpdate(WHEEL.offset(x, 1, 4), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            level.setBlockAndUpdate(WHEEL.offset(x, 0, 3), createBlock("brass_casing").defaultBlockState());
        }
        level.setBlockAndUpdate(WHEEL, BuiltInRegistries.BLOCK.getValue(ExerciseWheelGameTests.WHEEL)
                .defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        level.setBlockAndUpdate(WHEEL.south(), createBlock("shaft").defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        level.setBlockAndUpdate(WHEEL.south(2), createBlock("cogwheel").defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        var dog = FrenchieRegistry.FRENCHIE.get().spawn(level, WHEEL.west(2), EntitySpawnReason.COMMAND);
        Playtest.require(dog != null, "Could not spawn Pip");
        dog.setAge(0);
        dog.tame(p);
        dog.setCustomName(Component.literal(DOG_NAME));
        CompanionRoster.tamed(p, dog);
        Playtest.require(CompanionRoster.select(p, dog.getUUID()), "Could not select Pip for the whistle");
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BuiltInRegistries.ITEM.getValue(createId("goggles"))));
        p.setItemInHand(HAND, new ItemStack(FrenchieRegistry.FRENCHIE_WHISTLE.get()));
        return dog.getUUID();
    }

    private static boolean running(ServerPlayer p, UUID id) {
        return p.level().getEntity(id) instanceof FrenchieEntity dog && dog.isAlive() && dog.isOwnedBy(p)
                && dog.getName().getString().equals(DOG_NAME) && dog.runningOnWheel()
                && GlobalPos.of(p.level().dimension(), WHEEL).equals(dog.exerciseWheel())
                && p.level().getBlockEntity(WHEEL) instanceof ExerciseWheelEntity wheel
                && wheel.hasRunner(id) && wheel.getGeneratedSpeed() == 8 && shaftSpeed(p) == 8;
    }

    private static float shaftSpeed(ServerPlayer p) {
        return p.level().getBlockEntity(WHEEL.south()) instanceof KineticBlockEntity shaft
                ? Math.abs(shaft.getSpeed()) : Float.NaN;
    }

    private static void camera(ServerPlayer p, double x, double z) {
        p.teleportTo(p.level(), WHEEL.getX() + .5 + x, WHEEL.getY(), WHEEL.getZ() + .5 + z,
                Set.of(), 0, 0, true);
    }

    private static void look(Minecraft mc, Vec3 at) {
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.player.lookAt(Anchor.EYES, at);
    }

    private static void useWheel(Minecraft mc) {
        Playtest.require(mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(WHEEL),
                "The crosshair missed the exercise wheel");
        mc.gameMode.useItemOn(mc.player, HAND, (BlockHitResult) mc.hitResult);
    }

    private static void writeDog(Minecraft mc, UUID id) {
        try {
            Files.writeString(mc.gameDirectory.toPath().resolve(DOG_FILE), id.toString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static UUID readDog(Minecraft mc) {
        try {
            return UUID.fromString(Files.readString(mc.gameDirectory.toPath().resolve(DOG_FILE)).trim());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Block createBlock(String name) {
        return BuiltInRegistries.BLOCK.getValue(createId(name));
    }

    private static Identifier createId(String name) {
        return Identifier.fromNamespaceAndPath("create", name);
    }
}
