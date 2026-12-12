package net.j40climb.frenchies.common.entity.frenchie.frontpack;

import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;

import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.phys.Vec3;

/**
 * Event handler for Frenchie frontpack pickup/putdown interactions.
 *
 * Pickup: Carry from the owner menu.
 * Put down: Choose Put down in the packed dog menu, or remove the last equipped front pack.
 */
public class FrontpackEvents {

    public static boolean canCarry(ServerPlayer player, FrenchieEntity frenchie) {
        return frenchie.canOwnerInteract(player) && !frenchie.isBaby() && !frenchie.isPassenger()
                && !frenchie.isBellyRubPose() && !FrontpackEquipment.wornBy(player).isEmpty()
                && !FrontpackAttachments.pack(player).hasCarriedFrenchie();
    }

    public static boolean carry(ServerPlayer player, FrenchieEntity frenchie) {
        if (!canCarry(player, frenchie)) return false;

        // Server: serialize Frenchie to NBT and store in attachment
        frenchie.leaveExerciseWheel();
        CompanionRoster.packing(frenchie);
        frenchie.logistics().pause();
        CompoundTag frenchieNBT = CompanionNbt.save(frenchie);

        FrontpackData newData = new FrontpackData(
            true,
            frenchieNBT,
            player.level().getGameTime()
        );

        FrontpackAttachments.setPack(player, newData);
        Component hint = FrontpackEquipment.releaseHint();
        CompanionMessages.overlay(player, frenchie.hasCompanionJob()
                ? Component.translatable("frenchie.frenchies.order.packed", hint) : hint);

        // Despawn the entity
        CourierTrips.forget(frenchie);
        frenchie.discard();

        player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.9F, 1.0F);

        return true;
    }

    public static void releaseWhenUnequipped(ServerPlayer player) {
        if (!player.isAlive()) return;
        var data = FrontpackAttachments.packOrNull(player);
        if (data == null || !data.hasCarriedFrenchie()) return;
        if (!FrontpackEquipment.wornBy(player).isEmpty()) {
            if (data.releasePending()) FrontpackAttachments.setPack(player, data.withReleasePending(false));
            return;
        }
        if (data.releasePending() && player.tickCount % 10 != 0) return;
        if (!releaseNearby(player, data) && !data.releasePending()) {
            FrontpackAttachments.setPack(player, data.withReleasePending(true));
            CompanionMessages.overlay(player, Component.translatable("frenchie.frenchies.frontpack.wait_for_ground"));
        }
    }

    private static boolean releaseNearby(ServerPlayer player, FrontpackData data) {
        var position = CourierTrips.findLanding(player.level(), player.blockPosition(), player);
        return position != null && releaseAt(player, player.level(), data, position);
    }

    public static boolean putDown(Player player) {
        if (!(player instanceof ServerPlayer owner)) return false;
        FrontpackData data = FrontpackAttachments.packOrNull(owner);
        if (data == null || !data.hasCarriedFrenchie()) return false;

        ServerLevel level = owner.level();
        var type = FrenchieRegistry.FRENCHIE.get();
        // Use yaw for the ground target so looking down never puts the dog inside the floor.
        Vec3 forward = Vec3.directionFromRotation(0, owner.getYRot());
        BlockPos target = BlockPos.containing(owner.position().add(forward.scale(2)));
        if (level.isInWorldBounds(target) && level.hasChunkAt(target) && level.getFluidState(target).isEmpty()) {
            Vec3 position = DismountHelper.findSafeDismountLocation(type, level, target, true);
            if (position != null && releaseAt(owner, level, data, position)) return true;
        }
        if (releaseNearby(owner, data)) return true;
        CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.frontpack.no_safe_ground"));
        return false;
    }

    private static boolean releaseAt(Player player, ServerLevel level, FrontpackData data, Vec3 position) {
        var dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.TRIGGERED);
        if (dog == null) return false;
        CompanionNbt.load(dog, data.frenchieNBT());
        dog.snapTo(position, player.getYRot(), 0);
        if (!level.noCollision(dog, dog.getBoundingBox()) || !level.addFreshEntity(dog)) return false;

        FrontpackAttachments.setPack(player, FrontpackData.DEFAULT);
        if (dog.hasCompanionJob()) CompanionMessages.overlay(player, Component.translatable("frenchie.frenchies.order.resumed"));
        level.playSound(null, dog.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.9F, 1.0F);
        return true;
    }
}
