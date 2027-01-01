package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.block.MailboxBlockEntity;
import net.j40climb.frenchies.common.block.MailboxDirectory;
import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;
import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEvents;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsInteraction;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
//? if >=26.1 {
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;
//?}
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
//? if >=26.1 {
import net.minecraft.world.level.storage.TagValueInput;
//?}
//? if >=26.1 {
import net.minecraft.world.level.storage.TagValueOutput;
//?}
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Optional;
import java.util.Set;

final class FrenchieDeliveryGameTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void unequipPackedCourier(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        var level = h.getLevel();
        // prepareDelivery places the owner one block north, at the center of the ticking yard.
        var dog = h.spawnWithNoFreeWill(FrenchieRegistry.FRENCHIE.get(), 5, 1, 6);
        var parcel = prepareDelivery(owner, recipient, dog).copy();
        dog.setCustomName(Component.literal("Pip"));
        var id = dog.getUUID();
        var feet = owner.blockPosition();
        owner.snapTo(feet, 0, 0);
        // Suspend the player above the arena. There is no safe footing in any direction
        // until we build the platform under them.
        var release = feet.above(12);
        var area = new AABB(release).inflate(5, 16, 5);
        var chest = namedPack("Pip's carrier", 0x9E3145);
        var offhand = namedPack("Spare carrier", 0x497487);
        owner.setItemSlot(EquipmentSlot.CHEST, chest.copy());

        // The embedded GameTest connection has no network tick loop to drive ServerPlayer.doTick().
        h.onEachTick(owner::doTick);
        h.startSequence().thenExecuteAfter(4, () -> {
            var players = level.getServer().getPlayerList();
            h.assertTrue(players.getPlayer(owner.getUUID()) == owner && owner.isAlive() && !owner.isSpectator(),
                    "Courier owner unavailable before preview");
            h.assertTrue(recipient != owner && players.getPlayer(recipient.getUUID()) == recipient
                            && recipient.isAlive() && !recipient.isSpectator(),
                    "Delivery recipient unavailable before preview");
            h.assertTrue(level.getEntity(id) == dog && dog.isAlive() && dog.isOwnedBy(owner) && CompanionOrders.of(dog).free(),
                    "Courier missing or unavailable before preview at " + dog.position() + ", orders=" + CompanionOrders.of(dog));
            h.assertTrue(owner.isWithinEntityInteractionRange(dog, 0),
                    "Courier outside interaction range at " + dog.position() + ", owner=" + owner.position());
            h.assertTrue(ItemStack.matches(parcel, owner.getMainHandItem()), "Marked bundle changed before preview");
            click(owner, dog);
            h.assertTrue(dog.delivery().isDialogOpen(), "Bundle interaction did not open the delivery dialog");
            order(owner, dog, "choose " + recipient.getStringUUID());
            h.assertTrue(dog.delivery().isDialogOpen() && ItemStack.matches(parcel, owner.getMainHandItem()),
                    "Recipient selection closed the dialog or changed the marked bundle");
            order(owner, dog, "send " + recipient.getStringUUID());
            h.assertTrue(dog.isDelivering() && ItemStack.matches(parcel, dog.getParcel()) && owner.getMainHandItem().isEmpty(),
                    "Courier did not accept the marked parcel after send, dialog open=" + dog.delivery().isDialogOpen());
            owner.setShiftKeyDown(true);
            OwnerMenu.perform(owner, dog, OwnerMenu.Action.CARRY);
            h.assertTrue(FrontpackAttachments.pack(owner).hasCarriedFrenchie() && dog.isRemoved(), "Courier was not packed");
            owner.setItemInHand(InteractionHand.OFF_HAND, offhand.copy());
            owner.inventoryMenu.clicked(InventoryMenu.SHIELD_SLOT, 2, ContainerInput.SWAP, owner);
        }).thenExecuteAfter(8, () -> {
            h.assertTrue(FrontpackAttachments.pack(owner).hasCarriedFrenchie() && level.getEntity(id) == null
                            && ItemStack.matches(chest, owner.getItemBySlot(EquipmentSlot.CHEST))
                            && ItemStack.matches(offhand, owner.getInventory().getItem(2)) && owner.getOffhandItem().isEmpty(),
                    "Removing the spare pack changed custody while the chest pack was still equipped");
            owner.setNoGravity(true);
            owner.snapTo(release, 0, 0);
            owner.setDeltaMovement(Vec3.ZERO);
            owner.inventoryMenu.clicked(InventoryMenu.SHIELD_SLOT, 2, ContainerInput.SWAP, owner);
            owner.inventoryMenu.clicked(InventoryMenu.ARMOR_SLOT_START + 1, 1, ContainerInput.SWAP, owner);
        }).thenExecuteAfter(15, () -> {
            h.assertTrue(FrontpackAttachments.pack(owner).hasCarriedFrenchie() && FrontpackAttachments.pack(owner).releasePending()
                            && level.getEntity(id) == null,
                    "A blocked release lost the carried dog or spawned it in midair");
            h.assertTrue(owner.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                            && ItemStack.matches(chest, owner.getInventory().getItem(1))
                            && ItemStack.matches(offhand, owner.getOffhandItem()),
                    "Blocked release changed the removed chest pack");
            platform(h, release);
        }).thenWaitUntil(() -> h.assertTrue(!FrontpackAttachments.pack(owner).hasCarriedFrenchie() && level.getEntity(id) instanceof FrenchieEntity,
                "Clearing the obstruction did not release the original dog")).thenExecute(() -> {
            var restored = (FrenchieEntity) level.getEntity(id);
            h.assertTrue(restored.isOwnedBy(owner) && restored.getName().getString().equals("Pip") && restored.isDelivering()
                            && ItemStack.matches(parcel, restored.getParcel()),
                    "Released courier lost its owner, name or parcel");
            owner.setShiftKeyDown(false);
            click(owner, restored);
            assertCollected(h, owner, recipient, restored, parcel, area);
        }).thenExecuteAfter(12, () -> {
            var dogs = level.getEntitiesOfClass(FrenchieEntity.class, area, d -> d.isOwnedBy(owner));
            h.assertTrue(dogs.size() == 1 && dogs.getFirst() == level.getEntity(id)
                            && new AABB(release).inflate(5).intersects(dogs.getFirst().getBoundingBox())
                            && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                    "Repeated release lost or duplicated the original courier");
            assertCollected(h, owner, recipient, dogs.getFirst(), parcel, area);
            h.assertTrue(owner.getInventory().countItem(FrenchieRegistry.FRONT_PACK.get()) == 2
                            && ItemStack.matches(chest, owner.getInventory().getItem(1))
                            && ItemStack.matches(offhand, owner.getOffhandItem()),
                    "Release must retain the stowed chest pack and held spare, with the original name and dye");
            disconnect(recipient);
            disconnect(owner);
        }).thenSucceed();
    }

    private static void assertCollected(GameTestHelper h, ServerPlayer owner, ServerPlayer recipient,
                                        FrenchieEntity dog, ItemStack parcel, AABB area) {
        h.assertTrue(ItemStack.matches(parcel, owner.getMainHandItem()) && owner.getInventory().countItem(Items.BUNDLE) == 1
                        && recipient.getInventory().countItem(Items.BUNDLE) == 0,
                "Owner did not recover exactly one marked bundle and its contents");
        h.assertTrue(!dog.delivery().hasParcel() && !CompanionNbt.save(dog).contains("FrenchieParcel"),
                "Released courier retained a copy of the collected parcel");
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(Items.BUNDLE)).isEmpty(),
                "Release dropped an extra bundle in the yard");
    }

    static void pendingDeliveryReload(GameTestHelper h) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        var id = dog.getUUID();
        var expected = prepareDelivery(owner, recipient, dog).copy();
        var carrier = namedPack("Pip's carrier", 0x9E3145);
        owner.setItemSlot(EquipmentSlot.CHEST, carrier.copy());
        confirm(owner, recipient, dog);
        h.assertTrue(ItemStack.matches(dog.getParcel(), expected) && owner.getMainHandItem().isEmpty(),
                "Courier did not take the named bundle");
        owner.setShiftKeyDown(true);
        OwnerMenu.perform(owner, dog, OwnerMenu.Action.CARRY);
        var release = owner.blockPosition().above(12);
        owner.snapTo(release, 0, 0);
        owner.inventoryMenu.clicked(InventoryMenu.ARMOR_SLOT_START + 1, 1, ContainerInput.SWAP, owner);
        FrontpackEvents.releaseWhenUnequipped(owner);
        var pending = FrontpackAttachments.pack(owner);
        h.assertTrue(pending.hasCarriedFrenchie() && pending.releasePending() && level.getEntity(id) == null
                        && id.equals(CompanionNbt.uuid(pending.frenchieNBT(), "UUID").orElse(null)),
                "Removing the pack in midair did not leave the original courier pending");

        disconnect(owner);
        var returning = CompanionSafetyTests.reconnect(h, owner);
        // The embedded 26.x connection skips the configuration-stage player data load.
        //? if >=26.1 {
        var saved = level.getServer().getPlayerList().loadPlayerData(returning.nameAndId());
        h.assertTrue(saved.isPresent(), "Disconnect did not save the carrier's player data");
        CompanionNbt.load(returning, saved.orElseThrow());
        //?}
        returning.snapTo(release, 0, 0);
        h.assertTrue(FrontpackAttachments.pack(returning).equals(pending) && level.getEntity(id) == null
                        && ItemStack.matches(carrier, returning.getInventory().getItem(1))
                        && returning.getInventory().countItem(Items.BUNDLE) == 0
                        && recipient.getInventory().countItem(Items.BUNDLE) == 0,
                "Reload lost the pending courier, changed the pack or delivered the parcel early");
        platform(h, release);
        // The release platform is suspended twelve blocks above the old floor.
        // Keep the original recipient on it so walking to the handoff is possible.
        recipient.snapTo(release.offset(2, 0, 0), 0, 0);
        h.onEachTick(returning::doTick);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(level.getEntity(id) instanceof FrenchieEntity restored
                        && restored.isOwnedBy(returning) && ItemStack.matches(restored.getParcel(), expected)
                        && !FrontpackAttachments.pack(returning).hasCarriedFrenchie(),
                "Retry failed to release the original courier and bundle from the restored player"))
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) instanceof FrenchieEntity arrived
                                && arrived.handoffPhase() == 1 && ItemStack.matches(arrived.getParcel(), expected),
                        "Reloaded courier never brought the parcel to its recipient"))
                .thenExecute(() -> {
                    var arrived = (FrenchieEntity) level.getEntity(id);
                    click(recipient, arrived);
                    h.assertTrue(arrived.handoffPhase() == 2 && !arrived.delivery().hasParcel()
                                    && ItemStack.matches(recipient.getMainHandItem(), expected),
                            "First acceptance did not transfer the original parcel");
                    click(recipient, arrived);
                })
                .thenExecuteAfter(12, () -> {
                    var area = new AABB(release).inflate(6, 16, 6);
                    h.assertTrue(level.getEntity(id) instanceof FrenchieEntity signed && signed.isOwnedBy(returning)
                                    && !signed.delivery().hasParcel() && !CompanionNbt.save(signed).contains("FrenchieParcel")
                                    && level.getEntitiesOfClass(FrenchieEntity.class, area, d -> d.isOwnedBy(returning)).size() == 1
                                    && !FrontpackAttachments.pack(returning).hasCarriedFrenchie()
                                    && returning.getInventory().countItem(Items.BUNDLE) == 0
                                    && recipient.getInventory().countItem(Items.BUNDLE) == 1
                                    && ItemStack.matches(recipient.getMainHandItem(), expected)
                                    && level.getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(Items.BUNDLE)).isEmpty(),
                            "Repeated acceptance lost or duplicated the courier or the signed parcel");
                    CompanionTravelTests.disconnect(returning, recipient);
                }).thenSucceed();
    }

    private static ItemStack namedPack(String name, int color) {
        var stack = new ItemStack(FrenchieRegistry.FRONT_PACK.get());
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color));
        return stack;
    }

    static void compassOrders(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        try {
            var dog = h.spawnWithNoFreeWill(FrenchieRegistry.FRENCHIE.get(), 1, 1, 1);
            owner.snapTo(dog.position(), 0, 0);
            owner.setGameMode(GameType.SURVIVAL);
            owner.setItemInHand(HAND, new ItemStack(Items.BONE));
            click(owner, dog);
            h.assertTrue(dog.isOwnedBy(owner) && dog.isOrderedToSit() && owner.getInventory().countItem(Items.BONE) == 0
                            && owner.getInventory().countItem(FrenchieRegistry.FRENCHIE_WHISTLE.get()) == 1,
                    "Using a bone should consume it, tame and sit the dog, and grant its first whistle");
            owner.setItemInHand(HAND, new ItemStack(Items.COOKED_BEEF));
            click(owner, dog);
            h.assertTrue(dog.isInLove() && owner.getMainHandItem().isEmpty() && dog.isOrderedToSit(),
                    "Steak should feed the dog and preserve the sit order");
            var compass = new ItemStack(Items.COMPASS);
            owner.setItemInHand(HAND, compass);
            owner.setLastDeathLocation(Optional.empty());
            click(owner, dog);
            h.assertTrue(!dog.isDeathTracking() && dog.isOrderedToSit(), "No recorded death changed the sit order");
            owner.setLastDeathLocation(Optional.of(GlobalPos.of(owner.level().dimension(), dog.blockPosition().east(12))));
            click(owner, dog);
            h.assertTrue(dog.isDeathTracking() && !dog.isOrderedToSit() && owner.getMainHandItem() == compass,
                    "Compass interaction should start tracking without taking the compass");
            var parcel = parcel();
            owner.setItemInHand(HAND, parcel);
            click(owner, dog);
            h.assertTrue(dog.isDeathTracking() && !dog.isDelivering() && owner.getMainHandItem() == parcel,
                    "The bundle interrupted the active trail");
            owner.setItemInHand(HAND, ItemStack.EMPTY);
            click(owner, dog);
            h.assertTrue(!dog.isDeathTracking() && dog.isOrderedToSit(), "Empty hand should cancel tracking and sit");
        } finally {
            disconnect(owner);
        }
        h.succeed();
    }

    static void creativeParcel(GameTestHelper h) {
        var sender = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        try {
            var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 1, 1, 1);
            var expected = prepareDelivery(sender, recipient, dog).copy();
            sender.setGameMode(GameType.CREATIVE);
            confirm(sender, recipient, dog);
            h.assertTrue(dog.isDelivering() && sender.getMainHandItem().isEmpty(),
                    "Creative confirmation must transfer the exact bundle to the courier");
            click(sender, dog);
            h.assertTrue(!dog.isDelivering() && ItemStack.matches(expected, sender.getMainHandItem())
                            && sender.getInventory().countItem(Items.BUNDLE) == 1,
                    "Canceling a creative delivery must return the original contents exactly once");
        } finally {
            disconnect(recipient);
            disconnect(sender);
        }
        h.succeed();
    }

    static void packAndCancel(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        try {
            var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
            var expected = prepareDelivery(owner, recipient, dog);
            String target = recipient.getStringUUID();
            order(owner, dog, "send " + target);
            h.assertTrue(!dog.isDelivering() && owner.getMainHandItem() == expected, "Unsolicited command took cargo");
            click(owner, dog);
            order(owner, dog, "choose " + target);
            h.assertTrue(!dog.isDelivering() && owner.getMainHandItem() == expected, "Preview took cargo");
            owner.setItemInHand(HAND, new ItemStack(Items.BUNDLE));
            order(owner, dog, "send " + target);
            h.assertTrue(!dog.isDelivering() && owner.getMainHandItem().is(Items.BUNDLE),
                    "A confirmation for the full bundle accepted a different bundle");
            owner.setItemInHand(HAND, expected.copy());
            confirm(owner, recipient, dog);
            h.assertTrue(dog.isDelivering() && owner.getMainHandItem().isEmpty(), "Confirmation did not transfer custody");

            owner.setItemInHand(HAND, new ItemStack(Items.COMPASS));
            owner.setLastDeathLocation(Optional.of(GlobalPos.of(owner.level().dimension(), dog.blockPosition().north(7))));
            click(owner, dog);
            h.assertTrue(dog.isDelivering() && !dog.isDeathTracking(), "Compass interrupted the active delivery");

            owner.setItemInHand(HAND, ItemStack.EMPTY);
            owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
            owner.setShiftKeyDown(true);
            OwnerMenu.perform(owner, dog, OwnerMenu.Action.CARRY);

            h.assertTrue(FrontpackAttachments.pack(owner).hasCarriedFrenchie() && dog.isRemoved(), "Pickup left a second courier in the world");
            var release = BlockPos.containing(owner.position().add(0, 0, 2));
            h.getLevel().setBlockAndUpdate(release.below(), Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(release, Blocks.AIR.defaultBlockState());
            FrontpackEvents.putDown(owner);
            owner.setShiftKeyDown(false);
            var restored = (FrenchieEntity) h.getLevel().getEntity(dog.getUUID());
            h.assertTrue(restored != null && restored.isDelivering() && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                    "Release lost the delivery or left a second copy in the pack");
            click(owner, restored);
            h.assertTrue(!restored.isDelivering() && restored.isOrderedToSit()
                            && ItemStack.isSameItemSameComponents(expected, owner.getMainHandItem()),
                    "Cancel after packing did not return the original parcel and sit");
            order(owner, restored, "send " + target);
            h.assertTrue(!restored.isDelivering() && owner.getInventory().countItem(Items.BUNDLE) == 1
                            && recipient.getInventory().countItem(Items.BUNDLE) == 0, "Repeated confirmation duplicated the parcel");
        } finally {
            disconnect(recipient);
            disconnect(owner);
        }
        h.succeed();
    }

    static void cancelSignedDelivery(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
        var id = dog.getUUID();
        var expected = prepareDelivery(owner, recipient, dog).copy();
        recipient.snapTo(h.absoluteVec(new Vec3(7.5, 1, 5.5)), 0, 0);
        confirm(owner, recipient, dog);
        h.assertTrue(dog.isDelivering() && owner.getMainHandItem().isEmpty(), "The courier did not take the parcel");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(h.getLevel().getEntity(id) instanceof FrenchieEntity arrived
                        && arrived.handoffPhase() == 1 && ItemStack.matches(arrived.getParcel(), expected),
                "The courier did not arrive for a signature"))
                .thenExecute(() -> {
                    var arrived = (FrenchieEntity) h.getLevel().getEntity(id);
                    click(recipient, arrived);
                    h.assertTrue(arrived.handoffPhase() == 2 && arrived.getParcel().isEmpty()
                                    && ItemStack.matches(recipient.getMainHandItem(), expected),
                            "The recipient did not sign and take the named bundle");
                    owner.snapTo(arrived.position().add(0, 0, -1), 0, 0);
                    h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.CANCEL_JOB) == 1
                                    && arrived.handoffPhase() == 0 && !arrived.isDelivering(),
                            "Cancel Job failed during the empty-mouthed handoff reaction");
                })
                // The uncancelled look and glance take 60 + 12 ticks, then the courier departs.
                .thenExecuteFor(90, () -> h.assertTrue(h.getLevel().getEntity(id) instanceof FrenchieEntity stopped
                                && !stopped.isDelivering() && !stopped.delivery().hasParcel()
                                && owner.getInventory().countItem(Items.BUNDLE) == 0
                                && recipient.getInventory().countItem(Items.BUNDLE) == 1
                                && ItemStack.matches(recipient.getMainHandItem(), expected),
                        "The cancelled courier departed or changed custody of the signed bundle"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner, recipient)).thenSucceed();
    }

    static void unavailableStack(GameTestHelper h, boolean delivery) {
        var owner = CompanionTravelTests.player(h, 4.5, 5.5);
        var dog = CompanionTravelTests.dog(h, owner);
        var key = delivery ? "FrenchieParcel" : "LogisticsCargo";
        var saved = CompanionNbt.save(dog);
        var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var expected = parcel();
        var raw = (CompoundTag) ItemStack.CODEC.encodeStart(ops, expected).getOrThrow();
        raw.putString("id", "absent_provider:bundle");
        saved.put(key, raw.copy());
        if (delivery) {
            saved.putBoolean("FrenchieParcelRetained", true);
        } else {
            var dimension = h.getLevel().dimension();
            saved.put("LogisticsPickup", GlobalPos.CODEC.encodeStart(ops, GlobalPos.of(dimension, dog.blockPosition())).getOrThrow());
            saved.put("LogisticsDestination", GlobalPos.CODEC.encodeStart(ops, GlobalPos.of(dimension, dog.blockPosition().east(3))).getOrThrow());
            saved.putBoolean("LogisticsPaused", false);
        }
        dog = CompanionTravelTests.reload(h, dog, saved);
        h.assertTrue(delivery ? dog.delivery().hasUnresolvedParcel()
                        : dog.logistics().hasUnresolvedCargo() && dog.logistics().assigned() && dog.logistics().paused(),
                "A missing provider did not suspend the occupied " + key + " slot");
        h.assertTrue(OwnerMenu.respond(owner, dog.getUUID(), OwnerMenu.Action.CANCEL_JOB) == 0,
                "Cancel Job cleared an undecodable " + key);
        if (delivery) {
            click(owner, dog);
            h.assertTrue(!dog.delivery().collect(owner, HAND), "Owner collected an unresolved parcel");
        } else {
            h.assertTrue(!dog.logistics().clear(owner) && !dog.logistics().resume(owner),
                    "Unresolved cargo allowed the route to be cleared or resumed");
        }
        var resaved = CompanionNbt.save(dog);
        h.assertTrue(owner.getInventory().isEmpty() && raw.equals(resaved.get(key)),
                "Resaving changed the missing item ID, count, name or contents of " + key);
        // Simulate the provider returning by restoring just the ID, keeping the re-saved payload.
        ((CompoundTag) resaved.get(key)).putString("id", "minecraft:bundle");
        dog = CompanionTravelTests.reload(h, dog, resaved);
        if (delivery) {
            h.assertTrue(dog.delivery().collect(owner, HAND), "Could not collect the restored parcel");
        } else {
            h.getLevel().getServer().getCommands().performPrefixedCommand(owner.createCommandSourceStack(),
                    LogisticsInteraction.clearCommand(dog));
            h.assertTrue(!dog.logistics().assigned(), "The owner's clear command did not release the restored cargo");
        }
        h.assertTrue(ItemStack.matches(owner.getMainHandItem(), expected) && owner.getInventory().countItem(Items.BUNDLE) == 1
                        && !CompanionNbt.save(dog).contains(key),
                "Recovery lost or duplicated the original named bundle or its contents");
        disconnect(owner);
        h.succeed();
    }

    static void fullRecipient(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        var stranger = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 16, 2);
        var id = dog.getUUID();
        var level = h.getLevel();
        // Keep the owner, both recipients' positions and their landing pads in the same
        // test-loaded chunk. Adjacent terrain may still be generating in accelerated CI.
        BlockPos feet = ChunkPos.containing(dog.blockPosition()).getMiddleBlockPosition(dog.getBlockY());
        for (var pos : BlockPos.betweenClosed(feet.offset(-7, -1, -7), feet.offset(7, -1, 7))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        dog.snapTo(feet, 0, 0);
        var expected = prepareDelivery(owner, recipient, dog).copy();
        var start = dog.position();
        // The 96-block height difference requires a timed trip without a walkable connection.
        BlockPos address = feet.above(96).east(4);
        BlockPos moved = feet.above(96).west(4);
        platform(h, address);
        platform(h, moved);
        //? if >=26.1 {
        var bark = level.registryAccess().lookupOrThrow(Registries.WOLF_SOUND_VARIANT)
                .getOrThrow(WolfSoundVariants.PUGLIN).value().adultSounds().ambientSound();
        //?} else {
        /*var bark = net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.WOLF_AMBIENT);
        *///?}
        //? if <26.3 {
        var barkPosition = moved.getBottomCenter();
        //?} else {
        /*var barkPosition = Vec3.atBottomCenterOf(moved);
        *///?}
        var barks = GameTestEffects.sounds(recipient, bark.value(), barkPosition, 36);
        recipient.snapTo(address, 0, 0);
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            recipient.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        confirm(owner, recipient, dog);
        h.assertTrue(dog.isDelivering() && owner.getMainHandItem().isEmpty(),
                "The chooser should accept a player 96 blocks away");
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(!dog.isRemoved() && dog.position().distanceToSqr(start) >= 1,
                        "The dog never walked away from the owner"))
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) == null, "Courier never departed"))
                .thenExecute(() -> recipient.snapTo(moved, 0, 0))
                // Even after a short walk-off, this distance needs substantially more than the three-second base time.
                .thenExecuteFor(120, () -> h.assertTrue(level.getEntity(id) == null
                        && recipient.getInventory().countItem(Items.BUNDLE) == 0,
                        "Courier arrived before the distant destination's timer"))
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) instanceof FrenchieEntity arrived
                                && arrived.isDelivering() && arrived.distanceToSqr(recipient) < 36,
                        "Original Frenchie did not arrive at the recipient's new position"))
                .thenExecuteAfter(25, () -> {
                    var arrived = (FrenchieEntity) level.getEntity(id);
                    barks.close();
                    h.assertTrue(barks.count() == 1, "The arriving courier should greet the recipient with a single bark");
                    arrived = CompanionTravelTests.reload(h, arrived);
                    h.assertTrue(arrived.handoffPhase() == 1 && ItemStack.matches(arrived.getParcel(), expected),
                            "Reload did not preserve the waiting signature and its exact parcel");
                    click(recipient, arrived);
                    h.assertTrue(recipient.getInventory().countItem(Items.BUNDLE) == 0 && arrived.isDelivering(),
                            "A full inventory must leave the original parcel on the dog");
                    stranger.snapTo(arrived.position(), 0, 0);
                    click(stranger, arrived);
                    h.assertTrue(stranger.getInventory().countItem(Items.BUNDLE) == 0 && arrived.isDelivering(),
                            "A visitor should not be able to collect or recall someone else's delivery");
                    recipient.getInventory().setItem(7, ItemStack.EMPTY);
                })
                .thenExecuteAfter(25, () -> {
                    var arrived = (FrenchieEntity) level.getEntity(id);
                    h.assertTrue(arrived != null && arrived.isDelivering() && recipient.getInventory().getItem(7).isEmpty(),
                            "Making room must not accept the parcel automatically");
                    var held = recipient.getMainHandItem().copy();
                    click(recipient, arrived);
                    h.assertTrue(arrived.handoffPhase() == 2 && arrived.getParcel().isEmpty(),
                            "The empty-mouthed courier should look up after the recipient signs");
                    var berries = CompanionWhistleTests.named(new ItemStack(Items.GLOW_BERRIES, 3), "Trail berries");
                    recipient.setItemInHand(InteractionHand.OFF_HAND, berries.copy());
                    int berriesBefore = recipient.getInventory().countItem(Items.GLOW_BERRIES);
                    GameTestPlayers.interact(recipient, arrived, InteractionHand.OFF_HAND);
                    h.assertTrue(arrived.handoffPhase() == 2 && arrived.getParcel().isEmpty()
                                    && ItemStack.matches(recipient.getOffhandItem(), berries)
                                    && recipient.getInventory().countItem(Items.GLOW_BERRIES) == berriesBefore,
                            "The follow-up click changed the signed handoff or the recipient's berries");
                    h.assertTrue(ItemStack.matches(recipient.getMainHandItem(), held), "Acceptance consumed the held item");
                })
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(recipient.getInventory().getItem(7), expected)
                                && recipient.getInventory().countItem(Items.BUNDLE) == 1,
                        "A free slot should receive the original filled bundle exactly once"))
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) instanceof FrenchieEntity arrived
                                && arrived.handoffPhase() == 4,
                        "Courier did not glance back before returning"))
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) == null, "Courier never departed for home"))
                .thenExecuteFor(80, () -> h.assertTrue(level.getEntity(id) == null, "Return journey skipped the timer"))
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) instanceof FrenchieEntity returned
                                && !returned.isDelivering() && returned.isOwnedBy(owner) && returned.distanceToSqr(owner) < 36,
                        "Expected the courier beside its owner at " + owner.blockPosition() + ", found " + level.getEntity(id)))
                .thenExecute(() -> {
                    h.assertTrue(recipient.getInventory().countItem(Items.BUNDLE) == 1
                                    && owner.getInventory().countItem(Items.BUNDLE) == 0,
                            "Returning the dog must not transfer the delivered bundle again");
                    disconnect(recipient);
                    disconnect(stranger);
                    disconnect(owner);
                }).thenSucceed();
    }

    static void mailbox(GameTestHelper h, String outcome) {
        var sender = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        var level = h.getLevel();
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 16, 2);
        var id = dog.getUUID();
        // Adjacent GameTests may share a chunk. Keep both platforms inside the bounds of this pen.
        var feet = h.absolutePos(new BlockPos(3, 16, 5));
        platform(h, feet);
        dog.snapTo(feet, 0, 0);
        var expected = prepareDelivery(sender, recipient, dog).copy();
        var pos = feet.above(32);
        platform(h, pos);
        var block = FrenchieRegistry.MAILBOX.get();
        level.removeBlock(pos, false);
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        block.setPlacedBy(level, pos, level.getBlockState(pos), recipient, new ItemStack(block));
        var box = (MailboxBlockEntity) level.getBlockEntity(pos);
        var address = "mailbox " + box.id();
        var directory = MailboxDirectory.get(level.getServer());
        var originalAddress = directory.find(recipient.getUUID()).orElseThrow();
        var renamedOwner = "RenamedCourier";
        sender.snapTo(pos.east(), 0, 0);
        recipient.snapTo(pos.west(), 0, 0);
        h.assertTrue(box.getContainerSize() == 27 && box.canOpen(recipient) && box.stillValid(recipient)
                        && !box.canOpen(sender) && !box.stillValid(sender), "Only the nearby mailbox owner may open it");
        for (var face : Direction.values()) {
            h.assertTrue(box.getSlotsForFace(face).length == 0, "Hopper access exposed mailbox slots on " + face);
        }
        level.setBlockAndUpdate(pos.north(), Blocks.DIRT.defaultBlockState());
        h.assertTrue(sender.gameMode.destroyBlock(pos.north()), "The nearby sender could not break the ordinary control block");
        sender.gameMode.destroyBlock(pos);
        h.assertTrue(level.getBlockEntity(pos) == box, "A visitor broke the mailbox through normal player block removal");
        sender.snapTo(dog.position().add(0, 0, -1), 0, 0);
        var comparator = pos.south();
        if (outcome.equals("offline")) {
            level.setBlockAndUpdate(comparator, Blocks.COMPARATOR.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            level.setBlockAndUpdate(pos.north(), Blocks.REDSTONE_LAMP.defaultBlockState());
            expectMailSignal(h, comparator, 0);
        }
        var previous = parcel();
        previous.set(DataComponents.CUSTOM_NAME, Component.literal("Earlier delivery"));
        if (!outcome.equals("removed")) box.setItem(0, previous.copy());
        if (outcome.equals("full")) {
            for (int slot = 1; slot < box.getContainerSize(); slot++) {
                box.setItem(slot, new ItemStack(Items.STONE, 64));
            }
        }
        if (!outcome.equals("removed")) disconnect(recipient);
        click(sender, dog);
        order(sender, dog, "choose " + address);
        order(sender, dog, "send " + address);
        h.assertTrue(dog.isDelivering() && sender.getMainHandItem().isEmpty() && ItemStack.matches(dog.getParcel(), expected),
                "Confirming mailbox delivery did not transfer the exact bundle to the courier");
        var sequence = h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) == null, "Courier never entered transit"))
                .thenExecute(() -> {
                    if (outcome.equals("removed")) {
                        h.assertTrue(recipient.gameMode.destroyBlock(pos) && level.getBlockEntity(pos) == null,
                                "Owner could not break the mailbox while the parcel was in transit");
                        disconnect(recipient);
                    } else if (outcome.equals("renamed")) {
                        h.assertTrue(!renamedOwner.equals(originalAddress.name()), "Rename needs a different account name");
                        directory.refreshName(recipient.getUUID(), renamedOwner);
                        var current = directory.find(recipient.getUUID()).orElseThrow();
                        h.assertTrue(current.name().equals(renamedOwner) && current.owner().equals(originalAddress.owner())
                                        && current.id().equals(originalAddress.id()) && current.location().equals(originalAddress.location()),
                                "Refreshing an account name must preserve the mailbox owner, identity and location");
                    }
                })
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) instanceof FrenchieEntity returned
                                && returned.distanceToSqr(sender) < 36, "Courier never returned to its sender"))
                .thenExecute(() -> {
                    var returned = (FrenchieEntity) level.getEntity(id);
                    if (outcome.equals("offline") || outcome.equals("renamed")) {
                        h.assertTrue(!returned.isDelivering() && returned.getParcel().isEmpty()
                                        && sender.getInventory().countItem(Items.BUNDLE) == 0
                                        && box.countItem(Items.BUNDLE) == 2 && ItemStack.matches(box.getItem(0), previous)
                                        && ItemStack.matches(box.getItem(1), expected),
                                "Unexpected mailbox delivery: dog delivering=" + returned.isDelivering()
                                        + ", dog parcel=" + returned.getParcel() + ", sender bundles=" + sender.getInventory().countItem(Items.BUNDLE)
                                        + ", mailbox bundles=" + box.countItem(Items.BUNDLE) + ", previous matches="
                                        + ItemStack.matches(box.getItem(0), previous) + ", delivered matches=" + ItemStack.matches(box.getItem(1), expected)
                                        + ", mailbox at address=" + (level.getBlockEntity(pos) == box)
                                        + ", registered=" + directory.find(recipient.getUUID()));
                    } else {
                        if (returned.isDelivering()) click(sender, returned);
                        h.assertTrue(ItemStack.matches(sender.getMainHandItem(), expected) && returned.getParcel().isEmpty()
                                        && sender.getInventory().countItem(Items.BUNDLE) == 1,
                                "Failed mailbox delivery did not return exactly the original parcel");
                        if (outcome.equals("full")) {
                            h.assertTrue(ItemStack.matches(box.getItem(0), previous) && box.countItem(Items.STONE) == 26 * 64,
                                    "Full mailbox at " + pos + " changed: original matches=" + ItemStack.matches(box.getItem(0), previous)
                                            + ", stones=" + box.countItem(Items.STONE) + ", mailbox still present=" + (level.getBlockEntity(pos) == box));
                        }
                    }
                    disconnect(sender);
                });
        if (outcome.equals("offline")) {
            // Read the wired output, without forcing a neighbor update after delivery or collection.
            sequence.thenWaitUntil(() -> expectMailSignal(h, comparator, 2))
                    .thenExecute(() -> h.assertTrue(ItemStack.matches(box.removeItem(1, 1), expected),
                            "Collection must remove the delivered Bundle"))
                    .thenWaitUntil(() -> expectMailSignal(h, comparator, 1))
                    .thenExecute(() -> {
                        for (int slot = 1; slot <= 13; slot++) box.setItem(slot, new ItemStack(Items.STONE, 64));
                    })
                    .thenWaitUntil(() -> expectMailSignal(h, comparator, 8))
                    .thenExecute(() -> {
                        for (int slot = 14; slot < box.getContainerSize(); slot++) box.setItem(slot, new ItemStack(Items.STONE, 64));
                    })
                    .thenWaitUntil(() -> expectMailSignal(h, comparator, 15))
                    .thenExecute(() -> {
                        for (int slot = 0; slot < box.getContainerSize(); slot++) box.removeItem(slot, 64);
                    })
                    .thenWaitUntil(() -> expectMailSignal(h, comparator, 0));
        }
        sequence.thenSucceed();
    }

    private static void expectMailSignal(GameTestHelper h, BlockPos comparator, int expected) {
        var level = h.getLevel();
        h.assertTrue(level.getBlockState(comparator).is(Blocks.COMPARATOR), "Mailbox comparator missing");
        var pos = comparator.north();
        for (var direction : Direction.values()) {
            int power = level.getSignal(pos, direction);
            h.assertTrue(power == (expected == 0 ? 0 : 15), "Mailbox power on " + direction + " was " + power);
        }
        var lamp = level.getBlockState(pos.north());
        h.assertTrue(lamp.is(Blocks.REDSTONE_LAMP) && lamp.getValue(BlockStateProperties.LIT) == (expected != 0),
                "Adjacent lamp did not follow mail presence");
        int actual = level.getSignal(comparator, Direction.NORTH);
        h.assertTrue(actual == expected, "Mailbox comparator expected " + expected + " but read " + actual);
    }

    static void disconnectedRecipient(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 2, 1, 2);
        var expected = prepareDelivery(owner, recipient, dog).copy();
        var id = dog.getUUID();
        confirm(owner, recipient, dog);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getEntity(id) == null, "Courier never entered transit"))
                .thenExecute(() -> disconnect(recipient))
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getEntity(id) instanceof FrenchieEntity returned
                                && returned.isOwnedBy(owner) && returned.distanceToSqr(owner) < 36,
                        "A disconnect in transit should send the original courier back"))
                .thenExecute(() -> {
                    var returned = (FrenchieEntity) h.getLevel().getEntity(id);
                    if (returned.isDelivering()) click(owner, returned);
                    h.assertTrue(owner.getInventory().countItem(Items.BUNDLE) == 1
                                    && ItemStack.matches(owner.getMainHandItem(), expected)
                                    && !returned.isDelivering(),
                            "Missing recipient lost the parcel or duplicated the handoff");
                    disconnect(owner);
                }).thenSucceed();
    }

    static void crossDimension(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 2, 1, 2);
        var expected = prepareDelivery(owner, recipient, dog).copy();
        var id = dog.getUUID();
        var level = h.getLevel();
        var nether = level.getServer().getLevel(Level.NETHER);
        h.assertTrue(nether != null, "The test world needs a Nether");
        // Put the only free footing just across a chunk seam, independent of the GameTest origin.
        var scaled = BlockPos.containing(dog.getX() / 8, 132, dog.getZ() / 8);
        var address = new BlockPos(scaled.getX() & ~15, 132, (scaled.getZ() & ~15) + 8);
        var landing = address.west();
        var chunk = ChunkPos.containing(address);
        var landingChunk = ChunkPos.containing(landing);
        // Generate both entity-ticking borders before the accelerated clock starts. Only the
        // recipient gets a fixture ticket. The courier must still activate its own landing chunk.
        for (var nearby : ChunkPos.rangeClosed(chunk, 2).toList()) {
            nether.getChunk(nearby.x(), nearby.z());
        }
        for (var nearby : ChunkPos.rangeClosed(landingChunk, 2).toList()) {
            if (nearby.x() < chunk.x() - 2) nether.getChunk(nearby.x(), nearby.z());
        }
        nether.getChunkSource().addTicketWithRadius(TicketType.FORCED, chunk, 2);
        for (var pos : BlockPos.betweenClosed(address.offset(-2, -3, -2), address.offset(2, 3, 2))) {
            nether.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        nether.setBlockAndUpdate(address.below(), Blocks.STONE.defaultBlockState());
        nether.setBlockAndUpdate(landing.below(), Blocks.STONE.defaultBlockState());
        h.assertTrue(recipient.teleportTo(nether, address.getX() + 0.5, address.getY(), address.getZ() + 0.5,
                Set.of(), 0, 0, true), "The recipient could not enter the Nether");
        // Keep the parcel on the dog at arrival so the original UUID can be observed in both dimensions.
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            recipient.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(nether.areEntitiesActuallyLoadedAndTicking(chunk),
                        "The recipient did not finish entering the Nether"))
                .thenExecute(() -> {
                    h.assertTrue(recipient.level() == nether && recipient.blockPosition().equals(address)
                                    && recipient.isAlive() && !recipient.isSpectator(),
                            "Nether recipient was unavailable at the prepared address");
                    confirm(owner, recipient, dog);
                    h.assertTrue(dog.isDelivering() && ItemStack.matches(dog.getParcel(), expected)
                                    && owner.getInventory().countItem(Items.BUNDLE) == 0,
                            "The chooser did not transfer the marked bundle to the courier");
                })
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) == null,
                        "The courier never departed the Overworld"))
                .thenWaitUntil(() -> h.assertTrue(nether.getEntity(id) instanceof FrenchieEntity,
                        "The courier did not enter the Nether. Recipient at " + recipient.blockPosition()
                                + ", landing chunk ticking=" + CourierTrips.entitiesReady(nether, landingChunk)
                                + ", back in Overworld=" + (level.getEntity(id) != null)))
                .thenExecute(() -> {
                    var arrived = (FrenchieEntity) nether.getEntity(id);
                    h.assertTrue(level.getEntity(id) == null && arrived.isDelivering()
                                    && arrived.blockPosition().equals(landing) && arrived.distanceToSqr(recipient) < 36
                                    && recipient.getUUID().equals(arrived.delivery().waitingRecipient())
                                    && ItemStack.matches(arrived.getParcel(), expected)
                                    && recipient.getInventory().countItem(Items.BUNDLE) == 0,
                            "The original dog must wait across the seam with the intact parcel until acceptance");
                    recipient.getInventory().setItem(7, ItemStack.EMPTY);
                    var held = new ItemStack(Items.GLOW_BERRIES, 3);
                    recipient.setItemInHand(InteractionHand.OFF_HAND, held);
                    recipient.interactOn(nether.getEntity(id), InteractionHand.OFF_HAND, Vec3.ZERO);
                    h.assertTrue(held.getCount() == 3, "Off-hand acceptance fed the held berries to the dog");
                })
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(recipient.getInventory().getItem(7), expected),
                        "Cross-dimension delivery lost the filled bundle"))
                .thenWaitUntil(() -> h.assertTrue(nether.getEntity(id) == null
                                && level.getEntity(id) instanceof FrenchieEntity returned && !returned.isDelivering()
                                && returned.isOwnedBy(owner) && returned.distanceToSqr(owner) < 36,
                        "The dog never returned from the Nether"))
                .thenExecute(() -> {
                    var returned = (FrenchieEntity) level.getEntity(id);
                    h.assertTrue(ItemStack.matches(recipient.getInventory().getItem(7), expected)
                                    && recipient.getInventory().countItem(Items.BUNDLE) == 1
                                    && owner.getInventory().countItem(Items.BUNDLE) == 0
                                    && !returned.delivery().hasParcel() && !CompanionNbt.save(returned).contains("FrenchieParcel")
                                    && nether.getEntitiesOfClass(ItemEntity.class, new AABB(address).inflate(6),
                                            e -> e.getItem().is(Items.BUNDLE)).isEmpty()
                                    && level.getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(6),
                                            e -> e.getItem().is(Items.BUNDLE)).isEmpty(),
                            "Cross-dimension return lost, retained or duplicated the marked parcel");
                    nether.getChunkSource().removeTicketWithRadius(TicketType.FORCED, chunk, 2);
                    disconnect(recipient);
                    disconnect(owner);
                }).thenSucceed();
    }

    static void blockedDeparture(GameTestHelper h) {
        // A glass enclosure lets the owner click from inside but prevents the departure walk.
        for (BlockPos pos : BlockPos.betweenClosed(1, 0, 1, 5, 3, 5)) {
            boolean wall = pos.getX() == 1 || pos.getX() == 5 || pos.getZ() == 1 || pos.getZ() == 5;
            h.setBlock(pos, wall || pos.getY() == 0 || pos.getY() == 3 ? Blocks.GLASS : Blocks.AIR);
        }
        var owner = GameTestPlayers.connect(h);
        var recipient = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 3);
        var expected = prepareDelivery(owner, recipient, dog).copy();
        var landing = dog.blockPosition().above(40);
        platform(h, landing);
        recipient.snapTo(landing, 0, 0);
        var id = dog.getUUID();
        confirm(owner, recipient, dog);
        h.runAfterDelay(100, () -> h.assertTrue(h.getLevel().getEntity(id) == null,
                "An enclosed dog must be able to leave without finding a route"));
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getEntity(id) instanceof FrenchieEntity waiting
                                && waiting.distanceToSqr(recipient) < 16 && waiting.isDelivering()
                                && recipient.getInventory().countItem(Items.BUNDLE) == 0,
                        "The original dog must appear in front of the recipient before the bundle moves"))
                .thenExecute(() -> click(recipient, (FrenchieEntity) h.getLevel().getEntity(id)))
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(recipient.getMainHandItem(), expected),
                        "Courier never arrived across the blocked departure route"))
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getEntity(id) instanceof FrenchieEntity returned
                                && !returned.isDelivering() && returned.distanceToSqr(owner) < 36,
                        "Courier never returned after completing its blocked-route delivery"))
                .thenExecute(() -> {
                    h.assertTrue(recipient.getInventory().countItem(Items.BUNDLE) == 1
                                    && owner.getInventory().countItem(Items.BUNDLE) == 0,
                            "Blocked departure must produce one completed delivery");
                    disconnect(recipient);
                    disconnect(owner);
                }).thenSucceed();
    }

    static void unloadedHomeBed(GameTestHelper h) {
        var level = h.getLevel();
        var owner = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 2, 1, 2);
        var id = dog.getUUID();
        BlockPos start = dog.blockPosition();
        // Keep both the bed and its landing floor in a previously untouched chunk.
        BlockPos bed = ChunkPos.containing(start.east(640)).getMiddleBlockPosition(start.getY() + 12);
        var chunk = ChunkPos.containing(bed);
        prepareRemoteBed(h, bed);
        owner.getInventory().clearContent();
        owner.setItemInHand(HAND, parcel());
        owner.setGameMode(GameType.SURVIVAL);
        dog.tame(owner);
        dog.sitDown();
        //? if >=26.1 {
        var respawn = LevelData.RespawnData.of(level.dimension(), bed, 0, 0);
        //?}
        owner.setRespawnPosition(new ServerPlayer.RespawnConfig(respawn, false), false);
        owner.snapTo(dog.position().add(0, 0, -1), 0, 0);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(!level.hasChunkAt(bed), "Bed chunk never unloaded"))
                .thenExecute(() -> {
                    click(owner, dog);
                    h.assertTrue(owner.getMainHandItem().is(Items.BUNDLE), "Preview took the held bundle");
                    order(owner, dog, "choose home");
                    owner.setRespawnPosition(null, false);
                    order(owner, dog, "send home");
                    h.assertTrue(!dog.hasCompanionJob() && ItemStack.matches(owner.getMainHandItem(), parcel()),
                            "Clearing the remote bed between preview and confirmation consumed the bundle");
                    owner.setRespawnPosition(new ServerPlayer.RespawnConfig(respawn, false), false);
                    click(owner, dog);
                    order(owner, dog, "choose home");
                    order(owner, dog, "send home");
                    h.assertTrue(dog.isDelivering() && owner.getMainHandItem().isEmpty(),
                            "The owner could not confirm an unloaded bed");
                    owner.setRespawnPosition(null, false);
                })
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) == null, "Bed delivery never departed"))
                .thenExecuteAfter(200, () -> h.assertTrue(!level.hasChunkAt(bed) && level.getEntity(id) == null,
                        "The dog or destination chunk was simulated during long-distance transit"))
                .thenExecuteAfter(800, () -> {
                    // The owner visits after arrival, when the bed and waiting courier may have unloaded again.
                    level.getChunkSource().addTicketWithRadius(TicketType.PLAYER_SPAWN, chunk, 2);
                    level.getChunkAt(bed);
                    owner.snapTo(bed.north(2), 0, 0);
                })
                .thenWaitUntil(() -> h.assertTrue(level.getEntity(id) instanceof FrenchieEntity waiting
                                //? if <26.3 {
                                && waiting.isDelivering() && waiting.position().distanceToSqr(bed.getBottomCenter()) < 36,
                                //?} else {
                                /*&& waiting.isDelivering() && waiting.position().distanceToSqr(Vec3.atBottomCenterOf(bed)) < 36,
                                *///?}
                        "No waiting courier at the distant bed after the owner's visit"))
                .thenExecute(() -> {
                    var waiting = (FrenchieEntity) level.getEntity(id);
                    owner.snapTo(waiting.position().add(1, 0, 0), 0, 0);
                    click(owner, waiting);
                    h.assertTrue(!waiting.isDelivering() && waiting.isOrderedToSit()
                                    && ItemStack.matches(parcel(), owner.getMainHandItem())
                                    && owner.getInventory().countItem(Items.BUNDLE) == 1,
                            "The distant-bed delivery should return the original parcel once");
                    level.getChunkSource().removeTicketWithRadius(TicketType.PLAYER_SPAWN, chunk, 2);
                    disconnect(owner);
                }).thenSucceed();
    }

    static void legacyBedPickup(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        try {
            var level = h.getLevel();
            var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 2);
            owner.getInventory().clearContent();
            dog.tame(owner);
            dog.standUp();
            var id = dog.getUUID();
            BlockPos bed = dog.blockPosition().east();
            var bedState = Blocks.BLUE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
            level.setBlock(bed.west(), bedState.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
            level.setBlock(bed, bedState.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
            dog.snapTo(bed.north(), 0, 0);
            var expected = parcel();
            //? if >=26.1 {
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            //?} else {
            /*var output = new net.j40climb.frenchies.compat.ValueOutput(new net.minecraft.nbt.CompoundTag(), level.registryAccess());
            *///?}
            //? if >=26.1 {
            dog.saveWithoutId(output);
            //?} else {
            /*dog.saveWithoutId(output.tag());
            *///?}
            output.store("FrenchieHomeBed", GlobalPos.CODEC, GlobalPos.of(level.dimension(), bed));
            output.store("FrenchieParcel", ItemStack.CODEC, expected);
            output.putBoolean("FrenchieAtHandoff", true);
            var restored = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.LOAD);
            h.assertTrue(restored != null, "Could not create legacy courier");
            dog.discard();
            //? if >=26.1 {
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
            //?} else {
            /*restored.load(output.tag());
            *///?}
            h.assertTrue(level.addFreshEntity(restored) && id.equals(restored.getUUID()) && restored.isDelivering(),
                    "Loading a pre-timer bed delivery lost the courier or bundle");
            owner.snapTo(restored.position().add(0, 0, -1), 0, 0);
            click(owner, restored);
            h.assertTrue(!restored.isDelivering() && restored.isOrderedToSit()
                            && ItemStack.matches(expected, owner.getMainHandItem()) && owner.getInventory().countItem(Items.BUNDLE) == 1,
                    "The owner should still collect exactly one legacy parcel from the waiting dog");
        } finally {
            disconnect(owner);
        }
        h.succeed();
    }

    static void prepareRemoteBed(GameTestHelper h, BlockPos bed) {
        var level = h.getLevel();
        // Entity ticking needs a fully generated two-chunk border. Build that terrain before the
        // accelerated test starts so background world generation does not consume its tick budget.
        for (var nearby : ChunkPos.rangeClosed(ChunkPos.containing(bed), 2).toList()) {
            level.getChunk(nearby.x(), nearby.z());
        }
        platform(h, bed);
        for (var pos : BlockPos.betweenClosed(bed.offset(-2, 0, -2), bed.offset(2, 1, 2))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        var bedState = Blocks.BLUE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        level.setBlock(bed.west(), bedState.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
        level.setBlock(bed, bedState.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
    }

    private static void platform(GameTestHelper h, BlockPos feet) {
        for (var pos : BlockPos.betweenClosed(feet.offset(-3, -1, -3), feet.offset(3, -1, 3))) {
            h.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
    }

    private static ItemStack prepareDelivery(ServerPlayer owner, ServerPlayer recipient, FrenchieEntity dog) {
        dog.tame(owner);
        dog.sitDown();
        owner.setGameMode(GameType.SURVIVAL);
        owner.snapTo(dog.position().add(0, 0, -1), 0, 0);
        recipient.snapTo(dog.position().add(2, 0, 0), 0, 0);
        owner.getInventory().clearContent();
        recipient.getInventory().clearContent();
        var parcel = parcel();
        owner.setItemInHand(HAND, parcel);
        return parcel;
    }

    static ItemStack parcel() {
        var stack = new ItemStack(Items.BUNDLE);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Violet's delivery"));
        stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStackTemplate(Items.AMETHYST_SHARD, 7))));
        return stack;
    }

    static void confirm(ServerPlayer owner, ServerPlayer recipient, FrenchieEntity dog) {
        click(owner, dog);
        order(owner, dog, "choose " + recipient.getStringUUID());
        order(owner, dog, "send " + recipient.getStringUUID());
    }

    private static void click(ServerPlayer player, FrenchieEntity dog) {
        GameTestPlayers.interact(player, dog, HAND);
    }

    private static void order(ServerPlayer owner, FrenchieEntity dog, String choice) {
        owner.level().getServer().getCommands().performPrefixedCommand(owner.createCommandSourceStack(),
                "frenchiedelivery " + dog.getStringUUID() + " " + choice);
    }

    private static void disconnect(ServerPlayer player) {
        player.level().getServer().getPlayerList().remove(player);
    }
}
