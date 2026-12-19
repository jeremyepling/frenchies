package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayStages.BellyRub;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

final class TrickBellyTests {
    //? if >=26.4 {
    /*private static final SoundEvent WOOL_HIT = SoundEvents.WOOL.hitSound().orElseThrow().value();
    *///?} else {
    private static final SoundEvent WOOL_HIT = SoundEvents.WOOL_HIT;
    //?}
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void trick(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        owner.snapTo(dog.position().add(2.5, 0, 0), 0, 0);
        owner.setShiftKeyDown(false);
        owner.getInventory().clearContent();
        float health = dog.getHealth();
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie never settled"))
                .thenExecute(() -> GameTestPlayers.returnBallForTrick(h, owner, dog))
                .thenWaitUntil(() -> h.assertTrue(dog.trickStage() == 1, "Trick did not crouch"))
                .thenWaitUntil(() -> h.assertTrue(dog.trickStage() == 2, "Trick did not spring"))
                .thenWaitUntil(() -> h.assertTrue(dog.trickStage() == 3, "Trick did not flop"))
                .thenWaitUntil(() -> h.assertTrue(dog.trickStage() == 4, "Trick did not wiggle"))
                .thenWaitUntil(() -> h.assertTrue(dog.trickStage() == 5, "Trick did not roll upright"))
                .thenWaitUntil(() -> h.assertTrue(dog.trickStage() == 6, "Safe open ground did not allow a victory lap"))
                .thenWaitUntil(() -> h.assertTrue(dog.trickStage() == 0, "Trick did not finish"))
                .thenExecute(() -> h.assertTrue(dog.getHealth() == health && !dog.isOrderedToSit()
                        && dog.onGround(), "Trick damaged or stranded the Frenchie"))
                .thenSucceed();
    }

    static void belly(GameTestHelper h, boolean accept) {
        var owner = player(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        var id = dog.getUUID();
        owner.snapTo(dog.position().add(1.5, 0, 0), 90, 0);
        owner.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH, 13));
        var sequence = h.startSequence()
                .thenWaitUntil(() -> awaitOffer(h, owner, dog, BellyRub.LEAN_IN))
                .thenWaitUntil(() -> awaitOffer(h, owner, dog, BellyRub.NONE))
                .thenWaitUntil(() -> awaitOffer(h, owner, dog, BellyRub.WAITING));
        if (accept) {
            sequence.thenExecute(() -> affectionClick(h, dog, owner, BellyRub.RUBBING));
        }
        sequence.thenWaitUntil(() -> awaitOffer(h, owner, dog, BellyRub.NONE))
                .thenExecute(() -> {
                    assertFollowingDog(h, dog, owner, id);
                    h.assertTrue(owner.getOffhandItem().is(Items.TORCH) && owner.getOffhandItem().getCount() == 13,
                            "A natural affection offer changed the offhand torches");
                    CompanionTravelTests.disconnect(owner);
                }).thenSucceed();
    }

    private static void awaitOffer(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog, int stage) {
        owner.lookAt(Anchor.EYES, dog.getBoundingBox().getCenter());
        dog.getNavigation().stop();
        h.assertTrue(dog.bellyStage() == stage, "Expected natural affection stage " + stage + ", got " + dog.bellyStage());
    }

    static void pet(GameTestHelper h) {
        var owner = player(h);
        var visitor = player(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        var id = dog.getUUID();
        // A random walk during the facing-away control can leave the dog moving when the invitation starts.
        dog.goalSelector.removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal);
        h.assertTrue(!owner.getUUID().equals(visitor.getUUID()), "Owner and visitor need distinct identities");
        owner.snapTo(dog.position().add(1.5, 0, 0), -90, 0);
        visitor.snapTo(dog.position().add(0, 0, -2), 0, 0);
        owner.setItemInHand(HAND, ItemStack.EMPTY);
        owner.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie never settled"))
                .thenExecuteFor(35, () -> h.assertTrue(dog.bellyStage() == BellyRub.NONE,
                        "Standing nearby while facing away invited a pet"))
                .thenExecute(() -> owner.snapTo(dog.position().add(1.5, 0, 0), 90, 0))
                .thenWaitUntil(() -> awaitOffer(h, owner, dog, BellyRub.LEAN_IN))
                .thenExecute(() -> {
                    visitor.snapTo(dog.position().add(0, 0, -2), 0, 0);
                    try (var sounds = GameTestEffects.sounds(visitor, WOOL_HIT, dog.position(), 4)) {
                        GameTestPlayers.interact(visitor, dog, HAND);
                        h.assertTrue(dog.bellyStage() == BellyRub.LEAN_IN && sounds.count() == 0,
                                "A visitor accepted or cancelled the owner's invitation");
                    }
                    affectionClick(h, dog, owner, BellyRub.PETTING);
                    assertFollowingDog(h, dog, owner, id);
                })
                .thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.NONE,
                        "Petting did not end on its own"))
                .thenExecute(() -> {
                    assertFollowingDog(h, dog, owner, id);
                    CompanionTravelTests.disconnect(owner, visitor);
                }).thenSucceed();
    }

    static void orders(GameTestHelper h) {
        var owner = player(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        owner.snapTo(dog.position().add(1.5, 0, 0), 0, 0);
        owner.lookAt(Anchor.EYES, dog.getBoundingBox().getCenter());
        var id = dog.getUUID();
        var bed = new BlockPos(1, 1, 1);
        var home = GlobalPos.of(h.getLevel().dimension(), h.absolutePos(bed));
        h.setBlock(bed, FrenchieRegistry.DOG_BED.get());
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie never settled"))
                .thenExecute(() -> {
                    try (var sounds = GameTestEffects.sounds(owner, WOOL_HIT, dog.position(), 4)) {
                        GameTestPlayers.interact(owner, dog, HAND);
                        h.assertTrue(dog.isOrderedToSit(), "Quick right-click did not order sit");
                        owner.setItemInHand(HAND, new ItemStack(Items.COBBLESTONE, 7));
                        h.assertTrue(!GameTestPlayers.interact(owner, dog, HAND).consumesAction() && dog.isOrderedToSit(),
                                "An unrelated main-hand stack consumed the click or stood the dog up");
                        owner.setItemInHand(HAND, ItemStack.EMPTY);
                        GameTestPlayers.interact(owner, dog, HAND);
                        h.assertTrue(!dog.isOrderedToSit(), "Quick right-click did not resume following");
                        owner.setItemInHand(HAND, new ItemStack(Items.COBBLESTONE, 7));
                        h.assertTrue(!GameTestPlayers.interact(owner, dog, HAND).consumesAction()
                                        && !GameTestPlayers.interact(owner, dog, InteractionHand.OFF_HAND).consumesAction()
                                        && !dog.isOrderedToSit() && owner.getMainHandItem().getCount() == 7,
                                "A click with cobblestone and an empty offhand changed the follow order or held stack");
                        owner.setItemInHand(HAND, ItemStack.EMPTY);
                        h.assertTrue(dog.bellyStage() == BellyRub.NONE && sounds.count() == 0,
                                "Sit or follow played an affection response");
                    }
                    h.assertTrue(dog.assignPetBed(owner, home.pos())
                                    && OwnerMenu.respond(owner, id, OwnerMenu.Action.STAY) == 1
                                    && dog.isStayingAtPetBed() && home.equals(dog.petBed()),
                            "The owner could not put the dog in a bed stay before packing");
                    owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
                    owner.setShiftKeyDown(true);
                    GameTestPlayers.interact(owner, dog, HAND);
                    h.assertTrue(!dog.isRemoved(), "Opening the owner menu unexpectedly packed the dog");
                    h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.CARRY) == 1
                                    && dog.isRemoved() && FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                            "The worn Front Pack should pick up the Frenchie after Carry is selected");
                })
                .thenExecuteAfter(5, () -> {
                    owner.snapTo(h.absoluteVec(new Vec3(9.5, 1, 9.5)), 180, 0);
                    h.assertTrue(OwnerMenu.openPacked(owner)
                                    && OwnerMenu.respond(owner, id, OwnerMenu.Action.PUT_DOWN) == 1,
                            "The owner could not put down the packed Frenchie");
                    var released = h.getLevel().getEntity(id);
                    h.assertTrue(released instanceof FrenchieEntity && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                            "Putting down must restore the same Frenchie and clear the pack");
                    var restored = (FrenchieEntity) released;
                    h.assertTrue(restored.distanceToSqr(owner) <= 9
                                    && !home.pos().closerToCenterThan(restored.position(), FrenchieEntity.PET_BED_ROAM_RADIUS),
                            "Fixture must put the dog down beside the owner outside the assigned bed area");
                    h.assertTrue(!restored.isStayingAtPetBed() && !restored.isOrderedToSit() && !restored.hasHome()
                                    && home.equals(restored.petBed()),
                            "Putting down must resume Follow and retain the original bed assignment");
                })
                .thenExecuteAfter(5, () -> {
                    var restored = (FrenchieEntity) h.getLevel().getEntity(id);
                    h.assertTrue(!restored.isStayingAtPetBed() && home.equals(restored.petBed()),
                            "The bed stay reappeared after the released Frenchie ticked");
                    h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.STAY) == 1
                                    && restored.isStayingAtPetBed() && restored.isWithinHome(restored.blockPosition()),
                            "The released Frenchie could not be dismissed to the retained bed");
                    CompanionTravelTests.disconnect(owner);
                })
                .thenSucceed();
    }

    static void menuOrders(GameTestHelper h) {
        var owner = player(h);
        var visitor = player(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        var nearby = dog.position().add(1.5, 0, 0);
        owner.snapTo(nearby, 90, 0);
        visitor.snapTo(nearby, 90, 0);
        var id = dog.getUUID();
        h.assertTrue(OwnerMenu.respond(visitor, id, OwnerMenu.Action.SIT) == 0 && !dog.isOrderedToSit(),
                "Another player changed the dog's mode");
        h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.STAY) == 0, "Unassigned bed accepted stay");
        var bed = new net.minecraft.core.BlockPos(6, 1, 4);
        h.setBlock(bed, FrenchieRegistry.DOG_BED.get());
        h.assertTrue(dog.assignPetBed(owner, h.absolutePos(bed)) && OwnerMenu.respond(owner, id, OwnerMenu.Action.STAY) == 1
                        && dog.isStayingAtPetBed(), "Stay did not use the dog's assigned bed");
        h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.FOLLOW) == 1 && !dog.isStayingAtPetBed()
                        && !dog.isOrderedToSit() && dog.petBed() != null, "Follow did not release stay while preserving its bed");
        owner.snapTo(nearby.add(12, 0, 0), 90, 0);
        h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.SIT) == 0 && !dog.isOrderedToSit(),
                "Stale menu retained access after owner walked away");
        owner.snapTo(nearby, 90, 0);
        h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.SIT) == 1 && dog.isOrderedToSit(),
                "Owner menu failed to sit the dog");
        CompanionTravelTests.disconnect(owner, visitor);
        h.succeed();
    }

    static void menuCoat(GameTestHelper h) {
        var owner = player(h);
        var visitor = player(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.setVariant(FrenchieVariant.FAWN);
        dog.sitDown();
        owner.snapTo(dog.position().add(1, 0, 0), 90, 0);
        visitor.snapTo(dog.position().add(-1, 0, 0), -90, 0);
        var id = dog.getUUID();
        h.assertTrue(OwnerMenu.respond(visitor, id, OwnerMenu.Action.BRINDLE) == 0 && dog.getVariant() == FrenchieVariant.FAWN,
                "A visitor changed the owner's Frenchie coat");
        h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.BRINDLE) == 1 && dog.getVariant() == FrenchieVariant.BRINDLE
                        && dog.isOrderedToSit(), "Selecting Brindle did not recolor the seated Frenchie");
        var restored = CompanionTravelTests.reload(h, dog);
        h.assertTrue(restored.getVariant() == FrenchieVariant.BRINDLE && restored.isOwnedBy(owner)
                        && restored.getUUID().equals(id) && restored.isOrderedToSit(),
                "Reload lost the dog's coat, identity, owner or sit order");
        h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.FAWN) == 1 && restored.getVariant() == FrenchieVariant.FAWN
                        && restored.isOrderedToSit(), "Selecting Fawn failed to restore the coat on the same seated dog");
        CompanionTravelTests.disconnect(owner, visitor);
        h.succeed();
    }

    private static ServerPlayer player(GameTestHelper h) {
        var player = GameTestPlayers.connect(h);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        return player;
    }

    private static void affectionClick(GameTestHelper h, FrenchieEntity dog, ServerPlayer owner, int response) {
        var position = dog.position();
        try (var sounds = GameTestEffects.sounds(owner, WOOL_HIT, position, 4);
             var softSounds = GameTestEffects.sounds(owner, WOOL_HIT, position, 4,
                     packet -> packet.getSource() == SoundSource.NEUTRAL
                             && packet.getVolume() > 0 && packet.getVolume() <= 0.5F)) {
            GameTestPlayers.interact(owner, dog, HAND);
            h.assertTrue(dog.bellyStage() == response && !dog.isOrderedToSit(),
                    "Empty-hand interaction did not respond in the offered pose while keeping the follow order");
            h.assertTrue(sounds.count() == 1 && softSounds.count() == 1,
                    "Owner did not receive exactly one quiet affection sound near the Frenchie");
            GameTestPlayers.interact(owner, dog, HAND);
            h.assertTrue(dog.bellyStage() == response && !dog.isOrderedToSit() && sounds.count() == 1,
                    "An immediate second click changed the order or repeated the sound");
        }
    }

    private static void assertFollowingDog(GameTestHelper h, FrenchieEntity dog, ServerPlayer owner, UUID id) {
        h.assertTrue(h.getLevel().getEntity(id) == dog && dog.isAlive() && dog.isOwnedBy(owner) && !dog.isOrderedToSit(),
                "Affection changed the Frenchie's identity, ownership, or follow order");
    }
}
