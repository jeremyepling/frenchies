package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import io.netty.buffer.Unpooled;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackData;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEquipment;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEvents;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
//? if >=26.1 {
import net.minecraft.world.level.storage.TagValueInput;
//?}
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

final class FrenchieGameTests {
    static void wolfFoodBreeding(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 5.5);
        var first = CompanionTravelTests.dog(h, owner);
        var second = h.spawn(FrenchieRegistry.FRENCHIE.get(), 6, 1, 5);
        second.tame(owner);
        second.standUp();
        h.assertTrue(!first.isFood(new ItemStack(Items.GLOW_BERRIES)), "Glow berries still count as breeding food");
        var hand = InteractionHand.MAIN_HAND;
        owner.setItemInHand(hand, new ItemStack(Items.BEEF));
        GameTestPlayers.interact(owner, first, hand);
        h.assertTrue(first.isInLove() && owner.getMainHandItem().isEmpty(), "Raw beef did not feed the first adult");
        owner.setItemInHand(hand, new ItemStack(Items.COOKED_CHICKEN));
        GameTestPlayers.interact(owner, second, hand);
        h.assertTrue(second.isInLove() && owner.getMainHandItem().isEmpty(), "Cooked chicken did not feed the second adult");
        var pen = first.getBoundingBox().inflate(5);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(h.getLevel().getEntitiesOfClass(FrenchieEntity.class, pen,
                                FrenchieEntity::isBaby).size() == 1,
                        "The two adults did not breed a puppy after eating vanilla wolf food"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner))
                .thenSucceed();
    }

    static void sleepPoseSave(GameTestHelper helper) {
        var dog = helper.spawnWithNoFreeWill(FrenchieRegistry.FRENCHIE.get(), 1, 1, 1);
        // Seed the world with an existing side sleeper so this persistence check is deterministic.
        var sleeping = new CompoundTag();
        sleeping.putBoolean("IsSleeping", true);
        sleeping.putBoolean("SideSleeping", true);
        var registry = helper.getLevel().registryAccess();
        //? if >=26.1 {
        dog.readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, registry, sleeping));
        //?} else {
        /*dog.readAdditionalSaveData(sleeping);
        *///?}
        helper.assertTrue(dog.isFrenchieSleeping() && dog.usesSideSleepPose(), "Saved side sleeper lost its pose");
        var restored = CompanionTravelTests.reload(helper, dog);
        helper.assertTrue(restored.isFrenchieSleeping() && restored.usesSideSleepPose(), "Reload changed the sleeping pose");
        sleeping.remove("SideSleeping");
        //? if >=26.1 {
        restored.readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, registry, sleeping));
        //?} else {
        /*restored.readAdditionalSaveData(sleeping);
        *///?}
        helper.assertTrue(restored.isFrenchieSleeping() && !restored.usesSideSleepPose(), "Older saves should use the original sleep pose");
        helper.succeed();
    }

    static void ownerOrders(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var visitor = helper.makeMockPlayer(GameType.SURVIVAL);
        var dog = helper.spawnWithNoFreeWill(FrenchieRegistry.FRENCHIE.get(), 1, 1, 1);
        var oldTag = new CompoundTag();
        oldTag.putString("Pose", "unknown_pose");
        oldTag.putInt("Variant", -1);
        //? if >=26.1 {
        dog.readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), oldTag));
        //?} else {
        /*dog.readAdditionalSaveData(oldTag);
        *///?}
        helper.assertTrue(dog.getPose() == Pose.STANDING && dog.getVariant() == FrenchieVariant.FAWN,
                "Unsupported saved pose and coat should fall back to standing and fawn");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE));
        dog.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.isOwnedBy(owner) && dog.isOrderedToSit(), "Taming should make the new owner's dog sit");
        dog.mobInteract(visitor, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.isOrderedToSit() && dog.isSitting(), "A visitor changed the owner's sit order");
        // Adoption can put the new whistle in the hotbar slot the taming bone just freed.
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        dog.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(!dog.isOrderedToSit() && !dog.isSitting(), "Owner could not release the sit order");
        helper.succeed();
    }

    static void frontpackRespawnRelease(GameTestHelper helper) {
        var owner = GameTestPlayers.connect(helper);
        var players = helper.getLevel().getServer().getPlayerList();
        try {
            verifyRespawnRelease(helper, owner);
        } finally {
            // A death respawn replaces the connected ServerPlayer with a new instance.
            var connected = players.getPlayer(owner.getUUID());
            if (connected != null) players.remove(connected);
        }
        helper.succeed();
    }

    private static void verifyRespawnRelease(GameTestHelper helper, ServerPlayer owner) {
        var level = helper.getLevel();
        owner.setGameMode(GameType.SURVIVAL);
        var dog = helper.spawnWithNoFreeWill(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.setCustomName(Component.literal("Pip"));
        owner.snapTo(dog.position().add(0, 0, -1), 0, 0);
        UUID id = dog.getUUID();
        owner.setShiftKeyDown(true);

        var item = new ItemStack(FrenchieRegistry.FRONT_PACK.get());
        GameTestPlayers.interact(owner, dog, InteractionHand.MAIN_HAND);
        helper.assertTrue(!dog.isRemoved() && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(), "Empty-handed pickup without a worn pack succeeded");
        for (InteractionHand hand : InteractionHand.values()) {
            owner.setItemInHand(hand, item);
            GameTestPlayers.interact(owner, dog, hand);
            helper.assertTrue(!dog.isRemoved() && !FrontpackAttachments.pack(owner).hasCarriedFrenchie()
                            && owner.getItemInHand(hand) == item, "A pack held in " + hand + " counted as worn");
            owner.setItemInHand(hand, ItemStack.EMPTY);
        }
        owner.getInventory().setItem(9, item);
        GameTestPlayers.interact(owner, dog, InteractionHand.MAIN_HAND);
        helper.assertTrue(!dog.isRemoved() && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(), "A pack stowed in inventory counted as worn");
        owner.setItemSlot(EquipmentSlot.CHEST, owner.getInventory().removeItemNoUpdate(9));
        OwnerMenu.perform(owner, dog, OwnerMenu.Action.CARRY);
        helper.assertTrue(dog.isRemoved(), "Pickup left the original dog in the level");

        // Drive the same death respawn branch used by the server's respawn packet handler.
        //? if >=26.1 {
        owner.setRespawnPosition(new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(level.dimension(), dog.blockPosition(), 0, 0), true), false);
        //?} else {
        /*owner.setRespawnPosition(level.dimension(), dog.blockPosition(), 0, true, false);
        *///?}
        var respawned = level.getServer().getPlayerList().respawn(owner, false, Entity.RemovalReason.KILLED);
        GameTestPlayers.configure(respawned);
        respawned.setItemSlot(EquipmentSlot.CHEST, item);
        helper.assertTrue(FrontpackAttachments.pack(respawned).hasCarriedFrenchie(), "Death dropped the packed dog");

        BlockPos feet = helper.absolutePos(new BlockPos(5, 1, 4));
        BlockPos target = feet.south(2);
        for (BlockPos pos : BlockPos.betweenClosed(feet, target)) {
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        }
        respawned.snapTo(Vec3.atBottomCenterOf(feet), 0, 80);
        respawned.setShiftKeyDown(true);

        // A UUID collision also makes ServerLevel.addFreshEntity return false.
        var conflicting = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.COMMAND);
        helper.assertTrue(conflicting != null, "Could not create a dog for the duplicate UUID fixture");
        conflicting.setUUID(id);
        conflicting.snapTo(feet, 0, 0);
        helper.assertTrue(level.addFreshEntity(conflicting), "Could not set up duplicate UUID fixture");
        OwnerMenu.respond(respawned, id, OwnerMenu.Action.PUT_DOWN);
        helper.assertTrue(FrontpackAttachments.pack(respawned).hasCarriedFrenchie(), "A rejected entity spawn consumed the dog");
        conflicting.discard();

        OwnerMenu.respond(respawned, id, OwnerMenu.Action.PUT_DOWN);
        helper.assertTrue(!FrontpackAttachments.pack(respawned).hasCarriedFrenchie(), "Successful release left a second copy in the pack");
        var restored = level.getEntity(id);
        helper.assertTrue(restored instanceof FrenchieEntity, "Released dog " + id + " was absent at " + target
                + " (owner level " + respawned.level().dimension() + ", expected " + level.dimension() + ")");
        var pet = (FrenchieEntity) restored;
        helper.assertTrue(pet.getOwnerReference() != null && pet.getOwnerReference().getUUID().equals(owner.getUUID()),
                "Released dog had owner " + pet.getOwnerReference() + ", expected " + owner.getUUID());
        helper.assertTrue(pet.getName().getString().equals("Pip"), "Released dog's name was " + pet.getName());
        helper.assertTrue(restored.blockPosition().equals(target) && level.noCollision(restored, restored.getBoundingBox()),
                "Expected the released dog on clear ground at " + target + ", got " + restored.position());
        OwnerMenu.respond(respawned, id, OwnerMenu.Action.PUT_DOWN);
        helper.assertTrue(level.getEntity(id) == restored, "Repeat release replaced the dog");
    }

    static void frontpackSafeRelease(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 5.5);
        var dog = CompanionTravelTests.dog(h, owner);
        var id = dog.getUUID();
        owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
        var level = h.getLevel();
        var feet = owner.blockPosition();
        var forward = feet.south(2);
        // The forward landing tile itself is clear, but a wall separates it from the owner.
        for (var pos : BlockPos.betweenClosed(feet.south().west(2), feet.south().east(2).above(2))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        packMovingDog(h, owner, dog);
        h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.PUT_DOWN) == 1,
                "The pack should find a landing on the owner's side of the wall");
        dog = releasedDog(h, owner, id);
        h.assertTrue(dog.getZ() < feet.south().getZ(), "Put down moved the dog through the wall");
        packMovingDog(h, owner, dog);
        for (var pos : BlockPos.betweenClosed(feet.south().west(2), feet.south().east(2).above(2))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        for (var floor : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, -1, 2))) {
            if (!floor.equals(feet.below())) level.setBlockAndUpdate(floor, Blocks.POWDER_SNOW.defaultBlockState());
        }
        h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.PUT_DOWN) == 1,
                "Put down failed to recognize a powder snow surface");
        dog = releasedDog(h, owner, id);
        h.assertTrue(dog.position().distanceToSqr(Vec3.atBottomCenterOf(forward)) < 0.001,
                "Put down did not use the clear powder snow surface ahead");
        packMovingDog(h, owner, dog);
        owner.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        FrontpackEvents.releaseWhenUnequipped(owner);
        dog = releasedDog(h, owner, id);
        h.assertTrue(level.getBlockState(dog.blockPosition().below()).is(Blocks.POWDER_SNOW)
                        && dog.getY() == feet.getY() && !dog.getBoundingBox().intersects(owner.getBoundingBox()),
                "Automatic release placed the dog inside snow or on its owner");
        CompanionTravelTests.disconnect(owner);
        h.succeed();
    }

    private static void packMovingDog(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog) {
        dog.setDeltaMovement(0.25, -0.8, 0.5);
        dog.fallDistance = 8;
        h.assertTrue(OwnerMenu.respond(owner, dog.getUUID(), OwnerMenu.Action.CARRY) == 1 && dog.isRemoved()
                        && FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                "Could not pack the moving Frenchie");
    }

    private static FrenchieEntity releasedDog(GameTestHelper h, ServerPlayer owner, UUID id) {
        var pet = h.getLevel().getEntity(id);
        h.assertTrue(pet instanceof FrenchieEntity dog && dog.isOwnedBy(owner)
                        && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                "Release failed to transfer the original dog out of the pack");
        h.assertTrue(pet.getDeltaMovement().lengthSqr() == 0 && pet.fallDistance == 0,
                "Release restored the packed dog's previous velocity or fall distance");
        return (FrenchieEntity) pet;
    }

    static void frontpackBlockedRelease(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 5.5);
        var level = h.getLevel();
        var dog = h.spawnWithNoFreeWill(FrenchieRegistry.FRENCHIE.get(), 5, 1, 4);
        dog.tame(owner);
        dog.setCustomName(Component.literal("Scout"));
        UUID id = dog.getUUID();
        var pack = new ItemStack(FrenchieRegistry.FRONT_PACK.get());
        var wingedPack = new ItemStack(FrenchieRegistry.WINGED_FRONT_PACK.get());
        var releaseHint = FrontpackEquipment.releaseHint();
        var whistleHint = Component.translatable("item.frenchies.front_pack.whistle_release");
        var whistle = new ItemStack(FrenchieRegistry.FRENCHIE_WHISTLE.get());
        var packLore = pack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines();
        var wingedLore = wingedPack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines();
        h.assertTrue(packLore.contains(releaseHint) && wingedLore.contains(releaseHint),
                "Both pack tooltips should include the release hint");
        h.assertTrue(packLore.contains(whistleHint) && wingedLore.contains(whistleHint)
                        && whistle.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().contains(whistleHint),
                "The pack and whistle tooltips should describe calling a carried dog");
        owner.setItemSlot(EquipmentSlot.CHEST, pack.copy());
        owner.setShiftKeyDown(true);
        BlockPos feet = owner.blockPosition();
        BlockPos target = feet.south(2);
        var from = feet.offset(-2, 0, -2);
        var to = feet.offset(2, 2, 2);
        try (var pickupSounds = GameTestEffects.sounds(owner, SoundEvents.BUNDLE_INSERT, owner.position(), 16);
             var releaseSounds = GameTestEffects.sounds(owner, SoundEvents.BUNDLE_REMOVE_ONE, owner.position(), 16);
             var releaseHints = GameTestEffects.actionBar(owner, releaseHint)) {
            var torch = new ItemStack(Items.TORCH, 13);
            owner.setItemInHand(InteractionHand.OFF_HAND, torch.copy());
            GameTestPlayers.interact(owner, dog, InteractionHand.MAIN_HAND);
            h.assertTrue(!dog.isRemoved() && !dog.isOrderedToSit(), "Opening the menu with an offhand torch changed the dog");
            OwnerMenu.perform(owner, dog, OwnerMenu.Action.CARRY);
            var carried = FrontpackAttachments.pack(owner);
            h.assertTrue(carried.hasCarriedFrenchie() && dog.isRemoved() && level.getEntity(id) == null,
                    "Pickup should move the owned dog into the worn pack");
            h.assertTrue(pickupSounds.count() == 1 && releaseSounds.count() == 0,
                    "Successful pickup should send the pack insert sound once");
            h.assertTrue(releaseHints.count() == 1, "Successful pickup should send the release hint to the carrier");

            h.assertTrue(OwnerMenu.openPacked(owner), "Crouch-use in the air with an offhand torch did not open the packed dog's menu");
            h.assertTrue(OwnerMenu.respond(owner, UUID.randomUUID(), OwnerMenu.Action.PUT_DOWN) == 0
                            && FrontpackAttachments.pack(owner).equals(carried) && level.getEntity(id) == null
                            && ItemStack.matches(owner.getOffhandItem(), torch), "A stale menu released a different dog or consumed the torch");
            owner.setXRot(-45);
            for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
            OwnerMenu.respond(owner, id, OwnerMenu.Action.PUT_DOWN);
            h.assertTrue(FrontpackAttachments.pack(owner).equals(carried) && level.getEntity(id) == null,
                    "The blocked area should leave the dog in the pack");
            h.assertTrue(releaseSounds.count() == 0, "A blocked release played the release sound");

            for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                if (!pos.equals(target) && !pos.equals(target.above())) {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
            OwnerMenu.respond(owner, id, OwnerMenu.Action.PUT_DOWN);
            h.assertTrue(level.getEntity(id) instanceof FrenchieEntity restored && restored.isOwnedBy(owner)
                            && restored.getName().getString().equals("Scout") && !restored.blockPosition().equals(target)
                            && restored.distanceToSqr(Vec3.atBottomCenterOf(feet)) <= 9
                            && level.noCollision(restored, restored.getBoundingBox()),
                    "The blocked forward tile should release Scout onto nearby open ground");
            h.assertTrue(!FrontpackAttachments.pack(owner).hasCarriedFrenchie()
                            && ItemStack.matches(owner.getItemBySlot(EquipmentSlot.CHEST), pack) && ItemStack.matches(owner.getOffhandItem(), torch),
                    "Release should clear the carried dog and preserve the worn pack");
            h.assertTrue(pickupSounds.count() == 1 && releaseSounds.count() == 1,
                    "Successful release should send the pack removal sound once");

            var restored = level.getEntity(id);
            OwnerMenu.respond(owner, id, OwnerMenu.Action.PUT_DOWN);
            h.assertTrue(level.getEntity(id) == restored
                            && level.getEntitiesOfClass(FrenchieEntity.class, owner.getBoundingBox().inflate(4),
                                    pet -> pet.isOwnedBy(owner)).size() == 1,
                    "A repeated release should leave only the restored dog");
            h.assertTrue(releaseSounds.count() == 1, "A repeated release played a second removal sound");
        }
        CompanionTravelTests.disconnect(owner);
        h.succeed();
    }

    static void frontpackAppearance(GameTestHelper helper) {
        var saved = new CompoundTag();
        saved.putInt("Variant", FrenchieVariant.BRINDLE.getId());
        saved.putString("ServerOnly", "test data");
        var parcel = new CompoundTag();
        parcel.putString("secret_contents", "private");
        saved.put("FrenchieParcel", parcel);
        saved.putString("CustomName", "Pip");
        var full = new FrontpackData(true, saved, 123);
        var disk = (CompoundTag) FrontpackData.CODEC.encodeStart(NbtOps.INSTANCE, full.withReleasePending(true)).getOrThrow();
        helper.assertTrue(FrontpackData.CODEC.parse(NbtOps.INSTANCE, disk).getOrThrow().releasePending(),
                "Saving and reopening a blocked release must preserve the retry");
        disk.remove("releasePending");
        helper.assertTrue(FrontpackData.CODEC.parse(NbtOps.INSTANCE, disk).getOrThrow().equals(full),
                "A legacy pack without the retry flag must retain its original contents and remain equipped");
        var bytes = Unpooled.buffer();
        try {
            FrontpackData.STREAM_CODEC.encode(bytes, full);
            var visual = FrontpackData.STREAM_CODEC.decode(bytes);
            helper.assertTrue(visual.carriedCoat() == FrenchieVariant.BRINDLE && visual.pickupTimestamp() == 123
                    && !visual.frenchieNBT().contains("ServerOnly"), "Tracking clients should receive the coat without the saved entity data");
            helper.assertTrue(visual.frenchieNBT().getBooleanOr("FrenchieParcel", false)
                    && visual.frenchieNBT().getCompound("FrenchieParcel").isEmpty()
                    && "Pip".equals(visual.frenchieNBT().getStringOr("CustomName", "")),
                    "The carried label needs the dog's name and job without its cargo");
            helper.assertTrue(full.frenchieNBT().contains("ServerOnly"), "Visual sync changed the stored dog");
        } finally {
            bytes.release();
        }
        helper.succeed();
    }
}
