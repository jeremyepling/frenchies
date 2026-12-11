package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.play.SqueakyToyProjectile;
import net.j40climb.frenchies.common.item.SqueakyToyItem;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ToyThrowTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private ToyThrowTests() {}

    static void trajectory(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 1.5, 2.5);
        var shortThrow = new Flight();
        var full = new Flight();
        var overheld = new Flight();
        var sequence = shot(h.startSequence(), h, owner, 2.5, 4, shortThrow, "Short throw squeaker");
        sequence = shot(sequence.thenExecuteFor(16, owner::doTick), h, owner, 4.5,
                SqueakyToyItem.MAX_CHARGE_TICKS, full, "Full squeaker");
        shot(sequence.thenExecuteFor(16, owner::doTick), h, owner, 6.5,
                SqueakyToyItem.MAX_CHARGE_TICKS + 18, overheld, "Overheld squeaker")
                .thenExecute(() -> {
                    h.assertTrue(shortThrow.range >= 2 && shortThrow.range <= 10 && full.range > shortThrow.range + 8,
                            "Holding use should increase throw distance; short=" + shortThrow.range + ", full=" + full.range);
                    h.assertTrue(full.range >= 19 && full.range <= 20.05 && Math.abs(full.range - overheld.range) < 0.05,
                            "A full or overheld charge should land at the same 20-block limit; full="
                                    + full.range + ", overheld=" + overheld.range);
                    CompanionTravelTests.disconnect(owner);
                }).thenSucceed();
    }

    private static GameTestSequence shot(GameTestSequence sequence, GameTestHelper h, ServerPlayer owner,
                                         double z, int ticks, Flight result, String name) {
        var start = h.absoluteVec(new Vec3(1.5, 1, z));
        var lane = new AABB(start, start.add(22, 6, 0)).inflate(0.75);
        var toy = namedToy(name);
        sequence.thenExecute(() -> {
            owner.snapTo(start, -90, 0);
            owner.setOnGround(true);
            owner.setItemInHand(HAND, toy.copy());
        });
        return charge(sequence, h, owner, HAND, toy, ticks)
                .thenExecute(() -> {
                    result.projectile = launchedToy(h, lane, toy);
                    result.startHeight = result.projectile.getY();
                    result.highest = result.startHeight;
                })
                .thenWaitUntil(() -> {
                    result.highest = Math.max(result.highest, result.projectile.getY());
                    h.assertTrue(result.projectile.isRemoved(), "The projectile is still in flight");
                    var landed = landedToy(h, lane, toy);
                    h.assertTrue(result.highest > result.startHeight + 0.2 && landed.getY() < result.startHeight,
                            "A level throw should rise and then fall to the floor");
                    result.range = landed.position().subtract(start).horizontalDistance();
                    h.assertTrue(owner.getInventory().isEmpty(), "Landing duplicated the player's toy");
                });
    }

    static void impact(GameTestHelper h, boolean withTarget) {
        var owner = CompanionTravelTests.player(h, 1.5, 4.5);
        owner.snapTo(owner.position(), -90, withTarget ? 10 : 0);
        owner.setOnGround(true);
        for (var pos : BlockPos.betweenClosed(7, 1, 3, 7, 4, 5)) h.setBlock(pos, Blocks.STONE);
        var target = withTarget ? CompanionTravelTests.player(h, 4.5, 4.5) : null;
        float health = target == null ? 0 : target.getHealth();
        var toy = namedToy("Impact squeaker");
        owner.setItemInHand(HAND, toy.copy());
        var yard = owner.getBoundingBox().inflate(10);
        charge(h.startSequence(), h, owner, HAND, toy, SqueakyToyItem.MAX_CHARGE_TICKS)
                .thenExecute(() -> launchedToy(h, yard, toy))
                .thenWaitUntil(() -> {
                    var loose = landedToy(h, yard, toy);
                    var hit = h.relativeVec(loose.position());
                    if (target != null) {
                        h.assertTrue(hit.x >= 3.5 && hit.x <= 4.7 && target.getHealth() == health && target.hurtTime == 0,
                                "The projectile should drop at the struck player without damage; impact=" + hit);
                    } else {
                        h.assertTrue(hit.x >= 6.5 && hit.x < 7 && hit.y > 2,
                                "The first wall should stop the airborne toy on the near side; impact=" + hit);
                    }
                    h.assertTrue(owner.getInventory().isEmpty()
                                    && h.getLevel().getEntitiesOfClass(SqueakyToyProjectile.class, yard).isEmpty(),
                            "Impact should move the toy from the projectile to the ground exactly once");
                })
                .thenExecute(() -> {
                    CompanionTravelTests.disconnect(owner);
                    if (target != null) CompanionTravelTests.disconnect(target);
                }).thenSucceed();
    }

    static void cancel(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 5.5, 3.5);
        var toy = namedToy("Stowed squeaker");
        owner.setItemInHand(HAND, toy.copy());
        var yard = owner.getBoundingBox().inflate(10);
        h.startSequence()
                .thenExecute(() -> beginCharge(h, owner, HAND, toy))
                .thenExecuteFor(8, owner::doTick)
                .thenExecute(() -> {
                    h.assertTrue(owner.isUsingItem(), "The player should be charging before changing items");
                    owner.getInventory().setItem(8, owner.getMainHandItem());
                    owner.setItemInHand(HAND, new ItemStack(Items.STICK));
                    owner.doTick();
                    h.assertTrue(!owner.isUsingItem(), "Changing the held item did not cancel the charge");
                    owner.releaseUsingItem();
                    owner.setShiftKeyDown(false);
                })
                .thenExecuteFor(25, () -> h.assertTrue(ItemStack.matches(owner.getInventory().getItem(8), toy)
                                && owner.getInventory().countItem(toy.getItem()) == 1
                                && h.getLevel().getEntitiesOfClass(SqueakyToyProjectile.class, yard).isEmpty()
                                && h.getLevel().getEntitiesOfClass(ItemEntity.class, yard, item -> item.getItem().is(toy.getItem())).isEmpty(),
                        "Switching away and releasing use must leave the only named toy in the player's inventory"))
                .thenExecute(() -> CompanionTravelTests.disconnect(owner)).thenSucceed();
    }

    private static ItemStack namedToy(String name) {
        return CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()), name);
    }

    private static SqueakyToyProjectile launchedToy(GameTestHelper h, AABB bounds, ItemStack toy) {
        var projectiles = h.getLevel().getEntitiesOfClass(SqueakyToyProjectile.class, bounds);
        h.assertTrue(projectiles.size() == 1 && ItemStack.matches(projectiles.getFirst().getItem(), toy),
                "Release should launch exactly one projectile carrying the unchanged toy");
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, bounds, item -> item.getItem().is(toy.getItem())).isEmpty(),
                "Release spawned a loose copy before the projectile landed");
        return projectiles.getFirst();
    }

    static GameTestSequence charge(GameTestSequence sequence, GameTestHelper h, ServerPlayer owner,
                                   InteractionHand hand, ItemStack toy, int ticks) {
        return sequence.thenExecute(() -> beginCharge(h, owner, hand, toy))
                .thenExecuteFor(ticks, () -> {
                    owner.doTick();
                    h.assertTrue(owner.isUsingItem() && ItemStack.matches(owner.getItemInHand(hand), toy),
                            "Holding use should keep the unchanged toy in hand");
                })
                .thenExecute(() -> {
                    h.assertTrue(owner.getTicksUsingItem() == ticks, "Fixture did not hold use for the requested ticks");
                    owner.releaseUsingItem();
                    owner.setShiftKeyDown(false);
                    h.assertTrue(!owner.isUsingItem() && owner.getItemInHand(hand).isEmpty(),
                            "Releasing use should throw the toy from the active hand");
                });
    }

    static void beginCharge(GameTestHelper h, ServerPlayer owner, InteractionHand hand, ItemStack toy) {
        owner.setShiftKeyDown(false);
        owner.gameMode.useItem(owner, owner.level(), owner.getItemInHand(hand), hand);
        h.assertTrue(owner.isUsingItem() && owner.getUsedItemHand() == hand
                        && ItemStack.matches(owner.getItemInHand(hand), toy),
                "Pressing use while standing should begin charging without throwing the toy");
    }

    static ItemEntity landedToy(GameTestHelper h, AABB bounds, ItemStack toy) {
        var items = h.getLevel().getEntitiesOfClass(ItemEntity.class, bounds, item -> item.getItem().is(toy.getItem()));
        h.assertTrue(items.size() == 1 && ItemStack.matches(items.getFirst().getItem(), toy),
                "Expected exactly one dropped toy with its original components");
        return items.getFirst();
    }

    private static final class Flight {
        SqueakyToyProjectile projectile;
        double startHeight;
        double highest;
        double range;
    }
}
