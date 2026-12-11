package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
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
import net.minecraft.world.item.Items;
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
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE));
        float health = dog.getHealth();
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie never settled"))
                .thenExecute(() -> dog.mobInteract(owner, InteractionHand.MAIN_HAND))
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
                .thenExecuteFor(32, () -> {
                    dog.getNavigation().stop();
                    dog.setDeltaMovement(0, dog.getDeltaMovement().y, 0);
                    owner.snapTo(dog.position().add(1.5, 0, 0), 0, 0);
                })
                .thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.WAITING,
                        "Crouching beside the dog did not invite a belly pose"))
                .thenExecute(() -> {
                    owner.setShiftKeyDown(false);
                    affectionClick(h, dog, owner, BellyRub.RUBBING);
                })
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
                    assertFollowingDog(h, dog, owner, id);
                    owner.setShiftKeyDown(stayCrouched);
                })
                .thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.ROLL_OVER,
                        "An immediate crouch-click failed to request a roll"))
                .thenExecute(() -> h.assertTrue(h.getLevel().getGameTime() - clicked[0] <= 8,
                        "Click waited for the passive crouch invitation"));
        if (stayCrouched) {
            sequence.thenExecute(() -> {
                GameTestPlayers.interact(owner, dog, HAND);
                assertFollowingDog(h, dog, owner, id);
            }).thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.RUBBING,
                    "A second crouched click during rollover did not become a belly rub"));
        } else {
            sequence.thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.WAITING,
                    "Uncrouching immediately cancelled the requested roll"))
                    .thenExecute(() -> affectionClick(h, dog, owner, BellyRub.RUBBING));
        }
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
                .thenExecuteFor(45, () -> {
                    owner.lookAt(Anchor.EYES, dog.getBoundingBox().getCenter());
                    dog.getNavigation().stop();
                })
                .thenWaitUntil(() -> h.assertTrue(dog.bellyStage() == BellyRub.LEAN_IN,
                        "Standing still and looking at the Frenchie did not invite a pet"))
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
                    h.assertTrue(dog.isRemoved() && FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                            "The worn Front Pack should pick up the Frenchie on a crouch-click");
                    CompanionTravelTests.disconnect(owner);
                })
                .thenSucceed();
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
