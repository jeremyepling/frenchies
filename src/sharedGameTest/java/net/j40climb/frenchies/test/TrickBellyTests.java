package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayStages.BellyRub;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.UUID;

final class TrickBellyTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void trick(GameTestHelper h) {
        var owner = GameTestPlayers.connect(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        owner.snapTo(dog.position().add(2.5, 0, 0), 0, 0);
        owner.setShiftKeyDown(true);
        owner.getInventory().clearContent();
        float health = dog.getHealth();
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie never settled"))
                .thenExecute(() -> h.assertTrue(OwnerMenu.perform(owner, dog, OwnerMenu.Action.BACKFLIP), "Backflip was unavailable"))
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

    static void belly(GameTestHelper h) {
        var owner = player(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        owner.snapTo(dog.position().add(1.5, 0, 0), 0, 0);
        owner.setShiftKeyDown(true);
        var id = dog.getUUID();
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie never settled"))
                .thenExecuteFor(10, () -> h.assertTrue(dog.bellyStage() == BellyRub.NONE,
                        "A brief crouch was treated as a belly invitation"))
                .thenExecute(() -> h.assertTrue(OwnerMenu.perform(owner, dog, OwnerMenu.Action.BELLY_RUB),
                        "Owner could not request a belly rub"))
                .thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.RUBBING, "Menu belly rub did not start"))
                .thenExecute(() -> owner.snapTo(dog.position().add(6, 0, 0), 0, 0))
                .thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.NONE,
                        "Walking away left the dog upside down"))
                .thenExecute(() -> assertFollowingDog(h, dog, owner, id))
                .thenSucceed();
    }

    static void clickBelly(GameTestHelper h, boolean stayCrouched) {
        var owner = player(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        var id = dog.getUUID();
        long[] clicked = {0};
        var sequence = h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie never settled"))
                .thenExecute(() -> {
                    owner.snapTo(dog.position().add(1.5, 0, 0), 90, 0);
                    owner.setOnGround(true);
                    owner.setShiftKeyDown(true);
                    h.assertTrue(dog.bellyStage() == BellyRub.NONE, "Fixture began with an open invitation");
                    clicked[0] = h.getLevel().getGameTime();
                    GameTestPlayers.interact(owner, dog, HAND);
                    h.assertTrue(dog.bellyStage() == BellyRub.NONE, "Opening the menu forced a roll");
                    h.assertTrue(OwnerMenu.perform(owner, dog, OwnerMenu.Action.BELLY_RUB), "Menu refused belly rub");
                    assertFollowingDog(h, dog, owner, id);
                    owner.setShiftKeyDown(stayCrouched);
                })
                .thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.ROLL_OVER,
                        "An immediate crouch-click failed to request a roll"))
                .thenExecute(() -> h.assertTrue(h.getLevel().getGameTime() - clicked[0] <= 8,
                        "Click waited for the passive crouch invitation"));
        sequence.thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.RUBBING,
                "Menu did not continue from roll into a rub"));
        sequence.thenExecute(() -> {
            assertFollowingDog(h, dog, owner, id);
            owner.snapTo(dog.position().add(6, 0, 0), 0, 0);
        }).thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.NONE, "Walking away left the dog in a rub"))
        .thenExecute(() -> {
            assertFollowingDog(h, dog, owner, id);
            CompanionTravelTests.disconnect(owner);
        }).thenSucceed();
    }

    static void pet(GameTestHelper h) {
        var owner = player(h);
        var visitor = player(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        var id = dog.getUUID();
        h.assertTrue(!owner.getUUID().equals(visitor.getUUID()), "Owner and visitor need distinct identities");
        owner.snapTo(dog.position().add(1.5, 0, 0), -90, 0);
        visitor.snapTo(dog.position().add(0, 0, -2), 0, 0);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie never settled"))
                .thenExecuteFor(35, () -> h.assertTrue(dog.bellyStage() == BellyRub.NONE,
                        "Standing nearby while facing away invited a pet"))
                .thenExecute(() -> owner.snapTo(dog.position().add(1.5, 0, 0), 90, 0))
                .thenWaitUntil(() -> {
                    owner.lookAt(Anchor.EYES, dog.getBoundingBox().getCenter());
                    dog.getNavigation().stop();
                    h.assertTrue(dog.bellyStage() == BellyRub.LEAN_IN,
                            "Standing still and looking at the Frenchie did not invite a pet");
                })
                .thenExecute(() -> {
                    visitor.snapTo(dog.position().add(0, 0, -2), 0, 0);
                    try (var sounds = GameTestEffects.sounds(visitor, SoundEvents.WOOL_HIT, dog.position(), 4)) {
                        GameTestPlayers.interact(visitor, dog, HAND);
                        h.assertTrue(dog.bellyStage() == BellyRub.LEAN_IN && sounds.count() == 0,
                                "A visitor accepted or cancelled the owner's invitation");
                    }
                    affectionClick(h, dog, owner, BellyRub.PETTING);
                    assertFollowingDog(h, dog, owner, id);
                })
                .thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.NONE,
                        "Petting did not end on its own"))
                .thenExecute(() -> assertFollowingDog(h, dog, owner, id))
                .thenSucceed();
    }

    static void orders(GameTestHelper h) {
        var owner = player(h);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        dog.tame(owner);
        dog.standUp();
        owner.snapTo(dog.position().add(1.5, 0, 0), 0, 0);
        owner.lookAt(Anchor.EYES, dog.getBoundingBox().getCenter());
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie never settled"))
                .thenExecute(() -> {
                    try (var sounds = GameTestEffects.sounds(owner, SoundEvents.WOOL_HIT, dog.position(), 4)) {
                        GameTestPlayers.interact(owner, dog, HAND);
                        h.assertTrue(dog.isOrderedToSit(), "Quick right-click did not order sit");
                        GameTestPlayers.interact(owner, dog, HAND);
                        h.assertTrue(!dog.isOrderedToSit(), "Quick right-click did not resume following");
                        h.assertTrue(dog.bellyStage() == BellyRub.NONE && sounds.count() == 0,
                                "Sit or follow played an affection response");
                    }
                    owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
                    owner.setShiftKeyDown(true);
                    GameTestPlayers.interact(owner, dog, HAND);
                    h.assertTrue(!dog.isRemoved(), "Opening the owner menu unexpectedly packed the dog");
                    OwnerMenu.perform(owner, dog, OwnerMenu.Action.CARRY);
                    h.assertTrue(dog.isRemoved() && FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                            "The worn Front Pack should pick up the Frenchie after Carry is selected");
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
        try (var sounds = GameTestEffects.sounds(owner, SoundEvents.WOOL_HIT, position, 4);
             var softSounds = GameTestEffects.sounds(owner, SoundEvents.WOOL_HIT, position, 4,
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
