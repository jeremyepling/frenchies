package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

final class CompanionServer {
    private CompanionServer() {}

    static final UUID CAPTAIN = UUID.fromString("6ead329d-1399-4e5b-a646-d01716fccfdc");
    static final UUID RETRIEVER = UUID.fromString("eadfad9e-2071-47fd-95c9-86405af347d1");
    private static final Vec3 THROWER_START = new Vec3(17.75, 200, 0.5);
    private static final Vec3 RETRIEVER_START = new Vec3(14, 200, 0.5);
    private enum Stage { CAPTAIN, PREPARE_FETCH, FETCH, RETURN, FINISH, CROUCH, PICKUP, GLIDE }
    private static Stage stage = Stage.CAPTAIN;
    private static long fetchDeadline;
    private static PlayPose fetchPose = PlayPose.NONE;
    private static int observedRears;

    static boolean finished(ServerPlayer owner, ServerPlayer visitor, Path root) {
        var level = PlaytestLevel.of(owner);
        var courier = (FrenchieEntity) level.getEntity(DeliveryMultiplayerServer.DOG);
        switch (stage) {
            case CAPTAIN -> {
                if (!CaptainCourse.finished(owner, visitor)) return false;
                visitor.stopRiding();
                var dog = spawn(visitor, BlockPos.containing(RETRIEVER_START), RETRIEVER);
                // Start at the far edge of the lap, 1.25 blocks past its center. This
                // gives the dog a clear tangent instead of making it find the ring first.
                dog.snapTo(RETRIEVER_START, 180, 0);
                dog.sitDown();
                visitor.teleportTo(level, THROWER_START.x, THROWER_START.y, THROWER_START.z, Set.of(), 90, 15, true);
                fetchDeadline = level.getGameTime() + 100;
                stage = Stage.PREPARE_FETCH;
            }
            case PREPARE_FETCH -> {
                var dog = (FrenchieEntity) level.getEntity(RETRIEVER);
                require(level.getGameTime() < fetchDeadline, "Thrower and retriever did not settle on the fetch platform");
                if (dog == null || !dog.onGround() || !visitor.onGround() || visitor.isPassenger()
                        || visitor.position().distanceToSqr(THROWER_START) > 0.04) return false;
                dog.standUp();
                visitor.getInventory().setItem(8, visitor.getMainHandItem().copyAndClear());
                var toy = new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get());
                toy.set(DataComponents.CUSTOM_NAME, Component.literal("The pocket squeaker"));
                visitor.setItemInHand(InteractionHand.MAIN_HAND, toy);
                visitor.sendSystemMessage(Component.literal("FF fixture throw"));
                fetchDeadline = level.getGameTime() + 700;
                stage = Stage.FETCH;
            }
            case FETCH -> {
                var dog = (FrenchieEntity) level.getEntity(RETRIEVER);
                require(dog != null, "The retriever disappeared before picking up the toy");
                if (fetchPose != dog.playPose()) {
                    fetchPose = dog.playPose();
                    if (fetchPose == PlayPose.FETCH_REAR) observedRears++;
                }
                if (level.getGameTime() >= fetchDeadline) {
                    throw new IllegalStateException("Fetch never reached toy pickup. Current pose=" + fetchPose
                            + ", server rears=" + observedRears + ", run=" + frameExists(root, "fetch-run")
                            + ", rear1=" + frameExists(root, "fetch-rear-1") + ", rear2=" + frameExists(root, "fetch-rear-2")
                            + ", ready=" + frameExists(root, "fetch-ready") + ", released=" + frameExists(root, "toy-charge-released"));
                }
                if (!dog.getOffhandItem().is(FrenchieRegistry.SQUEAKY_TOY.get())) return false;
                require(visitor.getMainHandItem().isEmpty(), "Throw duplicated the toy");
                require(dog.distanceToSqr(visitor) > 2.5 * 2.5, "Fixture throw was too short to test the return");
                stage = Stage.RETURN;
            }
            case RETURN -> {
                var dog = (FrenchieEntity) level.getEntity(RETRIEVER);
                if (dog.distanceToSqr(visitor) > 1.8 * 1.8) return false;
                visitor.sendSystemMessage(Component.literal("FF fixture fetch"));
                stage = Stage.FINISH;
            }
            case FINISH -> {
                var dog = (FrenchieEntity) level.getEntity(RETRIEVER);
                if (!dog.getOffhandItem().isEmpty() || !frameExists(root, "fetch-celebration")) return false;
                require(frameExists(root, "courier-arrival") && frameExists(root, "toy")
                                && frameExists(root, "fetch-run") && frameExists(root, "fetch-rear-1")
                                && frameExists(root, "fetch-rear-2") && frameExists(root, "fetch-ready")
                                && frameExists(root, "toy-charge-partial") && frameExists(root, "toy-charge-full")
                                && frameExists(root, "toy-charge-released"), "Missing companion frame");
                require(visitor.getInventory().countItem(FrenchieRegistry.SQUEAKY_TOY.get()) == 1
                        && Component.literal("The pocket squeaker").equals(visitor.getMainHandItem().get(DataComponents.CUSTOM_NAME)),
                        "Toy handoff lost, changed or duplicated the named toy");
                owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.WINGED_FRONT_PACK.get()));
                owner.teleportTo(level, courier.getX() + 1.3, courier.getY(), courier.getZ(), Set.of(), 90, 15, true);
                owner.sendSystemMessage(Component.literal("FF flight crouch"));
                stage = Stage.CROUCH;
            }
            case CROUCH -> {
                if (!owner.isShiftKeyDown()) return false;
                require(owner.getMainHandItem().isEmpty() && courier.canOwnerInteract(owner),
                        "The crouching owner cannot open the nearby courier's menu");
                owner.sendSystemMessage(Component.literal("FF flight pickup"));
                stage = Stage.PICKUP;
            }
            case PICKUP -> {
                if (!owner.getData(FrenchieRegistry.FRENCH_FRONTPACK_DATA).hasCarriedFrenchie()) return false;
                require(level.getEntity(DeliveryMultiplayerServer.DOG) == null, "Front-pack pickup left a duplicate courier");
                owner.teleportTo(level, 48.5, 275, 0.5, Set.of(), 0, 0, true);
                visitor.setGameMode(GameType.SPECTATOR);
                visitor.setCamera(owner);
                owner.sendSystemMessage(Component.literal("FF flight glide"));
                visitor.sendSystemMessage(Component.literal("FF flight gesture"));
                stage = Stage.GLIDE;
            }
            case GLIDE -> {
                if (!frameExists(root, "elytra-gaze-recentered")) return false;
                require(owner.isFallFlying() && owner.getItemBySlot(EquipmentSlot.CHEST).is(FrenchieRegistry.WINGED_FRONT_PACK.get())
                                && owner.getData(FrenchieRegistry.FRENCH_FRONTPACK_DATA).hasCarriedFrenchie(),
                        "Completion requires the original carrier still gliding");
                return true;
            }
        }
        return false;
    }

    private static boolean frameExists(Path root, String name) {
        return Files.isRegularFile(root.resolve("Visitor/screenshots/" + name + ".png"));
    }

    static FrenchieEntity spawn(ServerPlayer owner, BlockPos pos, UUID id) {
        var dog = FrenchieRegistry.FRENCHIE.get().create(PlaytestLevel.of(owner), EntitySpawnReason.COMMAND);
        require(dog != null, "Frenchie spawn failed");
        dog.setUUID(id);
        dog.snapTo(pos, 180, 0);
        dog.tame(owner);
        require(PlaytestLevel.of(owner).addFreshEntity(dog), "Could not add Frenchie to world");
        return dog;
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new IllegalStateException(detail);
    }
}
