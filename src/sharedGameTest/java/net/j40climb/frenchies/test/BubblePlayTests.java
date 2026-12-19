package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayBubbleEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.common.entity.frenchie.play.PlaySafety;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.j40climb.frenchies.common.entity.frenchie.play.PlayPose.*;

final class BubblePlayTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static ServerPlayer blower(GameTestHelper h, double x, double z) {
        var player = CompanionTravelTests.player(h, x, z);
        player.setItemInHand(HAND, new ItemStack(FrenchieRegistry.BUBBLE_TOY.get()));
        player.setXRot(16);
        return player;
    }

    private static void blow(ServerPlayer player) {
        player.getMainHandItem().use(player.level(), player, HAND);
    }

    private static List<PlayBubbleEntity> bubbles(ServerPlayer player) {
        return player.level().getEntitiesOfClass(PlayBubbleEntity.class, player.getBoundingBox().inflate(9));
    }

    private static GameTestEffects contactSounds(ServerPlayer player) {
        // Expiration and terrain contact are silent. The puff itself uses the player sound channel.
        return GameTestEffects.sounds(player, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, player.position(), 81,
                packet -> packet.getSource() == net.minecraft.sounds.SoundSource.NEUTRAL);
    }

    private static void seedDirectPops(List<PlayBubbleEntity> puff) {
        long seed = 0;
        while (RandomSource.create(seed).nextInt(4) == 0) seed++;
        for (var bubble : puff) bubble.getRandom().setSeed(seed);
    }

    static void toy(GameTestHelper h) {
        var player = blower(h, 5.5, 3.5);
        var toy = player.getMainHandItem().copy();
        List<PlayBubbleEntity> first;
        try (var sounds = GameTestEffects.sounds(player, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, player.position(), 4)) {
            blow(player);
            first = bubbles(player);
            h.assertTrue(first.size() == 3, "A first use created " + first.size() + " bubbles");
            for (int i = 0; i < 10; i++) blow(player);
            h.assertTrue(sounds.count() == 1, "One puff and ten cooldown clicks produced " + sounds.count() + " sounds");
        }
        h.assertTrue(bubbles(player).size() == first.size(), "Repeated use bypassed the toy cooldown");
        var start = first.getFirst().position();
        h.startSequence().thenExecuteFor(45, player.getCooldowns()::tick)
                .thenExecute(() -> {
                    h.assertTrue(first.getFirst().position().distanceToSqr(start) > 0.02, "Bubble never drifted");
                    blow(player);
                    var second = bubbles(player).stream().filter(bubble -> !first.contains(bubble)).toList();
                    h.assertTrue(!second.isEmpty() && bubbles(player).size() <= 6,
                            "Second use failed or exceeded the local cap");
                    h.assertTrue(ItemStack.matches(toy, player.getMainHandItem()), "Use consumed or damaged the toy");
                }).thenExecuteAfter(125, () -> {
                    h.assertTrue(first.stream().allMatch(PlayBubbleEntity::isRemoved) && bubbles(player).isEmpty(),
                            "Unattended bubbles failed to expire");
                    CompanionTravelTests.disconnect(player);
                }).thenSucceed();
    }

    static void distantChase(GameTestHelper h) {
        var player = blower(h, 2.5, 4.5);
        player.setYRot(-90);
        player.setXRot(0);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 50, 1, 4);
        var outside = h.spawn(FrenchieRegistry.FRENCHIE.get(), 51, 1, 6);
        var pops = contactSounds(player);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround() && outside.onGround(),
                        "Waiting for both dogs to land in the lane"))
                .thenExecute(() -> {
                    dog.snapTo(player.position().add(48, 0, 0), 90, 0);
                    dog.setDeltaMovement(Vec3.ZERO);
                    outside.snapTo(player.position().add(49, 0, 2), 90, 0);
                    blow(player);
                    h.assertTrue(dog.bubblePlay().engaged(), "Blowing bubbles did not interest the dog 48 blocks away");
                    h.assertTrue(!outside.bubblePlay().engaged(), "An invitation reached beyond 48 blocks");
                })
                .thenExecuteAfter(12, () -> h.assertTrue(dog.playPose() == BUBBLE_APPROACH
                                && dog.distanceToSqr(player) < 47.5 * 47.5,
                        "The distant dog did not promptly run toward the new puff; " + CompanionPlayTests.playState(h, dog)))
                .thenWaitUntil(() -> h.assertTrue(pops.count() > 0, "No bubble contact after the 48-block chase; "
                        + CompanionPlayTests.playState(h, dog)))
                .thenWaitUntil(() -> h.assertTrue(!dog.bubblePlay().engaged(), "Distant pursuit failed to finish"))
                .thenExecute(pops::close)
                .thenExecute(() -> CompanionTravelTests.disconnect(player)).thenSucceed();
    }

    static void compactPuff(GameTestHelper h) {
        var player = blower(h, 5.5, 2.5);
        player.setYRot(0);
        blow(player);
        var puff = bubbles(player).stream().sorted(java.util.Comparator.comparingDouble(PlayBubbleEntity::getX)).toList();
        h.assertTrue(puff.size() == 3, "Expected three bubbles in an unobstructed puff");
        double initialSpan = puff.getLast().getX() - puff.getFirst().getX();
        h.assertTrue(initialSpan > 0.1 && initialSpan < 0.4, "Puff should start together, width=" + initialSpan);
        var middle = puff.get(1);
        Vec3 start = middle.position();
        double[] sideways = {0};
        h.startSequence().thenExecuteFor(15, () -> {
            for (var bubble : puff) {
                h.assertTrue(bubble.isAlive() && Math.abs(bubble.getX() - player.getX()) < 1.1,
                        "A bubble left the compact puff during the first 15 ticks");
            }
            sideways[0] = Math.max(sideways[0], Math.abs(middle.getX() - start.x));
        }).thenExecute(() -> {
            double forward = middle.getZ() - start.z;
            h.assertTrue(forward > 0.65 && forward < 2.3, "Bubble failed to drift forwards at a catchable pace: " + forward);
        }).thenExecuteFor(20, () -> sideways[0] = Math.max(sideways[0], Math.abs(middle.getX() - start.x)))
        .thenExecute(() -> {
            h.assertTrue(sideways[0] > 0.015 && sideways[0] < 0.5,
                    "The middle bubble should drift gently sideways as it floats, displacement=" + sideways[0]);
            CompanionTravelTests.disconnect(player);
        }).thenSucceed();
    }

    static void audience(GameTestHelper h) {
        var owner = blower(h, 5.5, 2.5);
        var second = blower(h, 4.5, 2.5);
        var third = blower(h, 6.5, 2.5);
        var dogs = new ArrayList<FrenchieEntity>();
        for (int x = 2; x <= 7; x++) {
            var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), x, 1, 6);
            dog.tame(owner);
            dog.standUp();
            dogs.add(dog);
        }
        var sitter = dogs.getLast();
        sitter.snapTo(h.absoluteVec(new Vec3(8.5, 1, 8.5)), 0, 0);
        sitter.sitDown();
        h.startSequence().thenExecuteAfter(4, () -> {
            blow(owner);
            blow(second);
            blow(third);
            h.assertTrue(bubbles(owner).size() <= 6, "Overlapping players exceeded the local production cap");
            long count = dogs.stream().filter(dog -> dog.bubblePlay().engaged()).count();
            h.assertTrue(count >= 2 && count <= 3, "Expected a small shared audience, got " + count);
        }).thenExecuteFor(220, () -> {
            h.assertTrue(dogs.stream().filter(dog -> dog.bubblePlay().engaged()).count() <= 3,
                    "Repeated blowing exceeded the audience cap");
            h.assertTrue(sitter.isOrderedToSit() && sitter.isSitting(),
                    "Bubble play made an ordered sitter stand up");
        }).thenExecuteAfter(10, () -> {
            h.assertTrue(dogs.stream().noneMatch(d -> d.bubblePlay().engaged()), "Bubble audience got stuck");
            CompanionTravelTests.disconnect(owner, second, third);
        }).thenSucceed();
    }

    static void pops(GameTestHelper h) {
        var owner = blower(h, 5.5, 2.5);
        var sitter = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 1);
        sitter.tame(owner);
        sitter.sitDown();
        var seat = sitter.position();
        var left = h.spawn(FrenchieRegistry.FRENCHIE.get(), 2, 1, 5);
        var right = h.spawn(FrenchieRegistry.FRENCHIE.get(), 8, 1, 5);
        var puff = new ArrayList<PlayBubbleEntity>();
        var pops = contactSounds(owner);
        Map<Integer, Set<PlayPose>> observed = Map.of(left.getId(), EnumSet.noneOf(PlayPose.class),
                right.getId(), EnumSet.noneOf(PlayPose.class));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(left.onGround() && right.onGround(), "Dogs have not landed"))
                .thenExecute(() -> {
                    blow(owner);
                    puff.addAll(bubbles(owner));
                    h.assertTrue(puff.size() == 3 && sitter.bubblePlay().engaged()
                            && left.bubblePlay().engaged() && right.bubblePlay().engaged(), "All three dogs should get an invitation");
                    // Exercise the direct-pop route for the shared puff. The nose pause has its own case.
                    seedDirectPops(puff);
                })
                .thenWaitUntil(() -> h.assertTrue(sitter.playPose() == BUBBLE_WATCH && sitter.isOrderedToSit(),
                        "Ordered sitter failed to watch its bubble"))
                .thenExecuteFor(225, () -> {
                    for (var dog : List.of(left, right)) observed.get(dog.getId()).add(dog.playPose());
                    h.assertTrue(sitter.isOrderedToSit() && sitter.isSitting()
                                    && (sitter.playPose() != BUBBLE_WATCH || sitter.position().distanceToSqr(seat) < 0.5),
                            "A seated watcher chased a bubble");
                }).thenExecute(() -> {
                    pops.close();
                    h.assertTrue(pops.count() == puff.size() && puff.stream().allMatch(PlayBubbleEntity::isRemoved),
                            "Expected a contact pop for every bubble, got " + pops.count()
                                    + "; dog poses " + observed + "; bubble ages " + puff.stream().map(b -> b.tickCount).toList());
                    h.assertTrue(observed.values().stream().allMatch(poses -> poses.contains(BUBBLE_POUNCE)),
                            "Both hunters must pounce; dog poses " + observed);
                    h.assertTrue(!left.bubblePlay().engaged() && !right.bubblePlay().engaged(),
                            "Both hunters must finish after popping the shared puff");
                    CompanionTravelTests.disconnect(owner);
                }).thenSucceed();
    }

    static void group(GameTestHelper h, boolean repeat) {
        group(h, repeat, false);
    }

    static void huntBesideBedStay(GameTestHelper h) {
        group(h, false, true);
    }

    static void separateFromStayingDog(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 8.5, 2.5);
        var staying = stayBesidePuff(h, owner);
        var hunter = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
        hunter.tame(owner);
        hunter.standUp();
        var start = new Vec3[1];
        var parked = new Vec3[1];
        var target = new PlayBubbleEntity[1];
        var pops = contactSounds(owner);

        h.startSequence().thenWaitUntil(() -> h.assertTrue(hunter.onGround() && staying.onGround(),
                        "Both dogs must be grounded before setting up the separation"))
                .thenExecute(() -> {
                    start[0] = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(5, 1, 5)));
                    double contact = (hunter.getBbWidth() + staying.getBbWidth()) * 0.5 - 0.02;
                    parked[0] = start[0].add(-contact, 0, 0);
                    // Hold the bed-stay dog at the contact edge so wandering cannot clear the overlap.
                    staying.setNoAi(true);
                    staying.snapTo(parked[0], 0, 0);
                    staying.setDeltaMovement(Vec3.ZERO);
                    hunter.snapTo(start[0], -90, 0);
                    hunter.setDeltaMovement(Vec3.ZERO);
                    h.assertTrue(staying.isStayingAtPetBed()
                                    && hunter.getBoundingBox().intersects(staying.getBoundingBox()),
                            "Fixture needs a live staying dog just inside the hunter's collision edge");
                    h.assertTrue(!PlaySafety.clearGroundSegment(hunter, start[0], start[0].add(0.73, 0, 0)),
                            "The ordinary sweep must include the initial overlap");
                    target[0] = bubble(h, hunter, 0.97, 1.25);
                    seedDirectPops(List.of(target[0]));
                })
                .thenWaitUntil(() -> h.assertTrue(hunter.getX() - start[0].x > 0.35
                                && !hunter.getBoundingBox().intersects(staying.getBoundingBox()),
                        "The bubble hunter could not take a clear step away from the staying dog"))
                .thenWaitUntil(() -> h.assertTrue(target[0].isRemoved() && pops.count() == 1,
                        "The hunter did not pop the original bubble after separating"))
                .thenExecute(() -> {
                    h.assertTrue(staying.isStayingAtPetBed() && !staying.bubblePlay().engaged()
                                    && staying.position().distanceToSqr(parked[0]) < 0.01,
                            "The step displaced the bed-stay dog or started a chase for it");
                    pops.close();
                    CompanionTravelTests.disconnect(owner);
                }).thenSucceed();
    }

    private static void group(GameTestHelper h, boolean repeat, boolean withBedStay) {
        var owner = blower(h, 5.5, 2.5);
        owner.setXRot(0);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 6);
        var staying = withBedStay ? stayBesidePuff(h, owner) : null;
        if (staying != null) {
            h.onEachTick(() -> h.assertTrue(staying.isStayingAtPetBed()
                            && switch (staying.playPose()) {
                                case BUBBLE_APPROACH, BUBBLE_BOW, BUBBLE_POUNCE, BUBBLE_NOSE -> false;
                                default -> true;
                            }, "The nearby dog broke its bed stay or hunted the bubbles"));
        }
        var pops = contactSounds(owner);
        var puff = new ArrayList<PlayBubbleEntity>();
        var sequence = h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Dog has not landed"))
                .thenExecute(() -> {
                    if (staying != null) h.assertTrue(staying.isStayingAtPetBed()
                                    && staying.distanceToSqr(owner) < dog.distanceToSqr(owner),
                            "The staying dog must be nearer the puffing player than the hunter");
                    blow(owner);
                    puff.addAll(bubbles(owner));
                    h.assertTrue(puff.size() == 3 && dog.bubblePlay().engaged(), "One puff should recruit the dog");
                });
        if (repeat) {
            var second = blower(h, 4.5, 2.5);
            second.setXRot(0);
            sequence.thenWaitUntil(() -> h.assertTrue(dog.playPose() == BUBBLE_APPROACH,
                            "Dog did not pursue the first puff"))
                    .thenExecute(() -> {
                        blow(second);
                        var added = bubbles(owner).stream().filter(bubble -> !puff.contains(bubble)).toList();
                        h.assertTrue(added.size() == 3 && puff.stream().allMatch(PlayBubbleEntity::isAlive),
                                "Expected two distinct puffs in flight together");
                        puff.addAll(added);
                        // Keep the six jumps inside the pursuit window. The nose-balancing pause has its own case.
                        seedDirectPops(puff);
                    })
                    .thenExecute(() -> CompanionTravelTests.disconnect(second));
        }
        sequence.thenWaitUntil(() -> h.assertTrue(pops.count() == puff.size() && puff.stream().allMatch(PlayBubbleEntity::isRemoved),
                        "One dog should retarget and pop all " + puff.size() + " bubbles, contacts=" + pops.count()
                                + ", ages=" + puff.stream().map(b -> b.tickCount).toList() + "; " + CompanionPlayTests.playState(h, dog)))
                .thenWaitUntil(() -> h.assertTrue(dog.onGround() && !dog.bubblePlay().engaged(),
                        "Dog kept hunting after the final pop"))
                .thenExecute(pops::close)
                .thenExecute(() -> CompanionTravelTests.disconnect(owner)).thenSucceed();
    }

    private static FrenchieEntity stayBesidePuff(GameTestHelper h, ServerPlayer owner) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 7, 1, 3);
        dog.tame(owner);
        dog.standUp();
        var bed = new BlockPos(8, 1, 3);
        h.setBlock(bed, FrenchieRegistry.DOG_BED.get());
        h.assertTrue(dog.stayAtPetBed(owner, h.absolutePos(bed)), "The nearer dog did not accept bed Stay");
        return dog;
    }

    static void delivery(GameTestHelper h) {
        var owner = blower(h, 5.5, 2.5);
        var recipient = CompanionTravelTests.player(h, 9.5, 8.5);
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
        dog.tame(owner);
        dog.standUp();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Dog has not landed"))
                .thenExecute(() -> {
                    blow(owner);
                    h.assertTrue(dog.bubblePlay().engaged(), "Toy did not recruit courier candidate; puff="
                            + bubbles(owner).size() + ", sleeping=" + dog.isFrenchieSleeping()
                            + ", sitting=" + dog.isSitting() + ", warned=" + dog.isWarningFlash());
                })
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == BUBBLE_APPROACH, "Dog never pursued its bubble; " + CompanionPlayTests.playState(h, dog)))
                .thenExecute(() -> {
                    owner.snapTo(dog.position().add(0, 0, -1), 0, 0);
                    owner.setItemInHand(HAND, new ItemStack(Items.BUNDLE));
                    FrenchieDeliveryGameTests.confirm(owner, recipient, dog);
                }).thenExecuteAfter(5, () -> {
                    h.assertTrue(dog.isDelivering() && dog.playPose() == NONE && !dog.bubblePlay().engaged(),
                            "Confirmed delivery did not immediately preempt bubble pursuit");
                    CompanionTravelTests.disconnect(owner, recipient);
                }).thenSucceed();
    }

    private static PlayBubbleEntity bubble(GameTestHelper h, FrenchieEntity dog, double height) {
        return bubble(h, dog, height, 2);
    }

    private static PlayBubbleEntity bubble(GameTestHelper h, FrenchieEntity dog, double height, double offset) {
        var bubble = new PlayBubbleEntity(FrenchieRegistry.PLAY_BUBBLE.get(), h.getLevel());
        bubble.setPos(dog.position().add(offset, height, 0));
        h.assertTrue(h.getLevel().addFreshEntity(bubble), "Could not place a reachable bubble");
        dog.bubblePlay().offer(bubble);
        h.assertTrue(dog.bubblePlay().engaged(), "Dog failed to accept a reachable bubble");
        return bubble;
    }

    static void vertical(GameTestHelper h) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
        PlayBubbleEntity[] target = new PlayBubbleEntity[1];
        Vec3[] freeCenter = new Vec3[1];
        double[] separation = {Double.POSITIVE_INFINITY};
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie has not landed"))
                .thenExecute(() -> target[0] = bubble(h, dog, 1.32))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == BUBBLE_POUNCE,
                        "Dog never jumped for the high bubble; " + CompanionPlayTests.playState(h, dog)))
                .thenExecute(() -> {
                    freeCenter[0] = target[0].position().add(0, 0.09, 0);
                    var velocity = dog.getDeltaMovement();
                    h.assertTrue(velocity.y > 0.12 && velocity.horizontalDistanceSqr() <= 0.06 * 0.06,
                            "Expected an upward jump with little forward travel, velocity=" + velocity);
                })
                .thenWaitUntil(() -> {
                    // Contact can precede this tick's observation. Compare against the last free position
                    // even on the attachment tick, never against a bubble already snapped to the muzzle.
                    if (target[0].isAlive() && target[0].noseDogId() == -1) {
                        freeCenter[0] = target[0].position().add(0, 0.09, 0);
                    }
                    var nose = PlayBubbleEntity.nosePosition(dog);
                    if (freeCenter[0] != null && !dog.onGround() && nose.y - dog.getY() >= 0.7) {
                        separation[0] = Math.min(separation[0], nose.distanceTo(freeCenter[0]));
                    }
                    h.assertTrue(target[0].isRemoved() || target[0].noseDogId() == dog.getId(),
                            "Jump never reached the high bubble");
                })
                .thenExecute(() -> h.assertTrue(separation[0] <= 0.32,
                        "Raised muzzle missed the bubble before contact, distance=" + separation[0]))
                .thenWaitUntil(() -> h.assertTrue(dog.onGround() && !dog.bubblePlay().engaged(),
                        "Dog did not land after the high jump"))
                .thenSucceed();
    }

    static void nose(GameTestHelper h) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
        PlayBubbleEntity[] target = new PlayBubbleEntity[1];
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie has not landed"))
                .thenExecute(() -> {
                    target[0] = bubble(h, dog, 0.84);
                    long seed = 0;
                    while (RandomSource.create(seed).nextInt(4) != 0) seed++;
                    target[0].getRandom().setSeed(seed);
                })
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == BUBBLE_BOW, "No bow before the pounce; " + CompanionPlayTests.playState(h, dog)))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == BUBBLE_POUNCE, "Dog never pounced"))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == BUBBLE_NOSE && target[0].noseDogId() == dog.getId(),
                        "Bubble never settled on the Frenchie's nose"))
                .thenWaitUntil(() -> h.assertTrue(target[0].isRemoved() && (!dog.onGround() || dog.getDeltaMovement().y > 0),
                        "The nose bubble failed to pop with a surprised hop"))
                .thenWaitUntil(() -> h.assertTrue(dog.onGround() && !dog.bubblePlay().engaged() && dog.playPose() == NONE,
                        "Frenchie never resumed normal activity after landing"))
                .thenSucceed();
    }

    static void unreachable(GameTestHelper h) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie has not landed"))
                .thenExecute(() -> {
                    var target = bubble(h, dog, 0.84);
                    target.setPos(target.position().add(0, 4, 0));
                    target.setDeltaMovement(Vec3.ZERO);
                }).thenExecuteAfter(65, () -> h.assertTrue(!dog.bubblePlay().engaged() && dog.playPose() == NONE,
                        "Frenchie kept chasing a bubble too high to reach"))
                .thenSucceed();
    }

    static void retryObstructedPounce(GameTestHelper h) {
        var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 3, 1, 5);
        var level = h.getLevel();
        var observer = CompanionTravelTests.player(h, 8.5, 8.5);
        var pops = contactSounds(observer);
        PlayBubbleEntity[] target = new PlayBubbleEntity[1];
        BlockPos[] ceiling = new BlockPos[1];
        h.startSequence().thenWaitUntil(() -> h.assertTrue(dog.onGround(), "Frenchie has not landed"))
                .thenExecute(() -> {
                    target[0] = bubble(h, dog, 0.84, 0.25);
                    long seed = 0;
                    while (RandomSource.create(seed).nextInt(4) != 0) seed++;
                    target[0].getRandom().setSeed(seed);
                }).thenWaitUntil(() -> h.assertTrue(dog.playPose() == BUBBLE_BOW,
                        "Frenchie did not prepare to pounce"))
                .thenExecute(() -> {
                    ceiling[0] = dog.blockPosition().above();
                    h.assertTrue(level.getBlockState(ceiling[0]).isAir(), "Pounce fixture needs open headroom");
                    level.setBlockAndUpdate(ceiling[0], Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                    h.assertTrue(level.noCollision(dog, dog.getBoundingBox()) && dog.hasLineOfSight(target[0])
                                    && !PlaySafety.clearGroundSegment(dog, dog.position(), dog.position()),
                            "The slab must block the hop without intersecting the dog or hiding the bubble");
                }).thenExecuteFor(7, () -> {
                    h.assertTrue(target[0].isAlive() && dog.hasLineOfSight(target[0]),
                            "The same bubble must stay in sight under the slab");
                    var towardBubble = target[0].position().add(target[0].getDeltaMovement().scale(3)).subtract(dog.position());
                    h.assertTrue(towardBubble.horizontalDistance() < 0.47,
                            "The bubble drifted far enough to require another approach");
                    h.assertTrue(dog.bubblePlay().engaged() && dog.onGround() && dog.getDeltaMovement().y <= 0
                                    && dog.playPose() != BUBBLE_POUNCE,
                            "Frenchie abandoned its target or pounced while the hop was blocked");
                }).thenExecute(() -> {
                    level.removeBlock(ceiling[0], false);
                    h.assertTrue(PlaySafety.clearGroundSegment(dog, dog.position(), dog.position()),
                            "Removing the slab did not clear the hop");
                }).thenWaitUntil(() -> h.assertTrue(dog.playPose() == BUBBLE_POUNCE && dog.getDeltaMovement().y > 0,
                        "Frenchie did not retry the pounce after the slab was removed"))
                .thenWaitUntil(() -> h.assertTrue(dog.playPose() == BUBBLE_NOSE && target[0].noseDogId() == dog.getId(),
                        "The retried pounce missed the original bubble"))
                .thenWaitUntil(() -> h.assertTrue(target[0].isRemoved() && pops.count() == 1
                                && (!dog.onGround() || dog.getDeltaMovement().y > 0),
                        "The original bubble never popped with a surprised hop"))
                .thenExecute(pops::close)
                .thenExecute(() -> CompanionTravelTests.disconnect(observer))
                .thenSucceed();
    }
}
