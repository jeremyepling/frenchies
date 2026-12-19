package net.j40climb.frenchies.test;

import com.mojang.logging.LogUtils;
import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.play.SqueakyToyProjectile;
import net.j40climb.frenchies.common.entity.frenchie.reaction.DangerReaction;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.InventoryMenu;
//? if >=26.1 {
import net.minecraft.world.inventory.ContainerInput;
//?} else {
/*import net.minecraft.world.inventory.ClickType;
*///?}
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;
import java.util.function.BooleanSupplier;

final class SeededLifecycleGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final int PACK_SLOT = 1;
    private static final int TOY_SLOT = 2;
    private static final int PARCEL_SLOT = 3;
    private static final int MAX_ACTION_TICKS = 850;

    private enum Action {
        EQUIP, CARRY, UNEQUIP, PUT_DOWN, TRAVEL, ORDER, WEATHER, DAMAGE, RESCUE,
        RELOAD, THROW, RETURN_TOY, START_DELIVERY, CANCEL_DELIVERY
    }

    static int maxTicks() {
        return 40 + stepCount() * MAX_ACTION_TICKS;
    }

    static void run(GameTestHelper helper) {
        long seed = setting("FRENCHIES_LIFECYCLE_SEED", 20261219L);
        int steps = stepCount();
        var scenario = new SeededLifecycleGameTest(helper, seed, steps);
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { scenario.disconnect(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) {
                scenario.logFailure();
                scenario.disconnect();
            }
        });
        LOGGER.info("Seeded Frenchie lifecycle starting seed={} steps={}", seed, steps);
        helper.startSequence().thenExecuteFor(maxTicks(), scenario::tick);
    }

    private static int stepCount() {
        long steps = setting("FRENCHIES_LIFECYCLE_STEPS", 72);
        if (steps < 32 || steps > 100_000) {
            throw new IllegalArgumentException("FRENCHIES_LIFECYCLE_STEPS must be in 32..100000");
        }
        return (int) steps;
    }

    private static long setting(String name, long fallback) {
        String raw = System.getenv(name);
        return raw == null || raw.isBlank() ? fallback : Long.parseLong(raw);
    }

    private final GameTestHelper h;
    private final Random random;
    private final long seed;
    private final int steps;
    private final ServerPlayer owner;
    private final ServerPlayer recipient;
    private final UUID id;
    private final AABB yard;
    private final ItemStack pack = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.FRONT_PACK.get()), "Pilot carrier");
    private final ItemStack toy = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get()), "Pilot squeaker");
    private final ItemStack parcel = FrenchieDeliveryGameTests.parcel();
    private final EnumMap<Action, Integer> exercised = new EnumMap<>(Action.class);
    private final List<String> history = new ArrayList<>();

    private Action action;
    private BooleanSupplier ready;
    private String phase = "setup";
    private long deadline;
    private int completed;
    private int sinceDelivery;
    private boolean worn;
    private boolean sitting;
    private boolean carryingToy;
    private boolean onDelivery;
    private boolean packedDelivery;
    private boolean travelledPacked;
    private boolean reloadedDelivery;
    private boolean reloadedToy;
    private boolean failed;
    private CompoundTag packed;

    private SeededLifecycleGameTest(GameTestHelper h, long seed, int steps) {
        this.h = h;
        this.seed = seed;
        this.steps = steps;
        random = new Random(seed);
        owner = CompanionTravelTests.player(h, 5.5, 3.5);
        recipient = CompanionTravelTests.player(h, 8.5, 8.5);
        var dog = CompanionTravelTests.dog(h, owner);
        dog.setAge(0);
        id = dog.getUUID();
        yard = new AABB(h.absoluteVec(Vec3.ZERO), h.absoluteVec(new Vec3(10, 5, 10))).inflate(2);
        owner.getInventory().setItem(PACK_SLOT, pack.copy());
        owner.getInventory().setItem(TOY_SLOT, toy.copy());
        owner.getInventory().setItem(PARCEL_SLOT, parcel.copy());
    }

    private void tick() {
        if (failed) return;
        try {
            advance();
        } catch (RuntimeException error) {
            logFailure();
            throw error;
        }
    }

    private void advance() {
        owner.doTick();
        if (ready != null) {
            if (ready.getAsBoolean()) {
                ready = null;
                finishAction();
            } else {
                h.assertTrue(now() < deadline, "Timed out waiting for " + phase + " at step " + (completed + 1));
            }
        } else if (completed == steps) {
            var missing = EnumSet.allOf(Action.class);
            missing.removeAll(exercised.keySet());
            h.assertTrue(missing.isEmpty(), "Seeded run missed actions " + missing);
            h.assertTrue(packedDelivery && travelledPacked && reloadedDelivery && reloadedToy,
                    "Seeded run missed a cargo or packed travel transition");
            h.assertTrue(packed == null && !onDelivery && !carryingToy && !dog().hasCompanionJob() && !dog().hasToyJob(),
                    "Seeded run left the dog packed or with a stuck job");
            LOGGER.info("Seeded Frenchie lifecycle passed seed={} steps={} coverage={} packedDelivery={} travelledPacked={} reloadedDelivery={} reloadedToy={}",
                    seed, steps, exercised, packedDelivery, travelledPacked, reloadedDelivery, reloadedToy);
            h.succeed();
            return;
        } else {
            action = choose();
            phase = action.name();
            history.add((completed + 1) + " begin " + phase + " " + state());
            perform(action);
            if (ready == null) finishAction();
        }
    }

    private Action choose() {
        if (steps - completed <= 3) {
            if (packed != null) return Action.PUT_DOWN;
            if (onDelivery) return Action.CANCEL_DELIVERY;
            if (carryingToy) return Action.RETURN_TOY;
            return Action.ORDER;
        }
        var allowed = EnumSet.noneOf(Action.class);
        if (packed != null) {
            if (!travelledPacked) return Action.TRAVEL;
            allowed.addAll(EnumSet.of(Action.UNEQUIP, Action.PUT_DOWN));
            if (action != Action.TRAVEL && exercised.size() == Action.values().length) allowed.add(Action.TRAVEL);
        } else if (onDelivery) {
            if (!reloadedDelivery) return Action.RELOAD;
            if (!packedDelivery && sinceDelivery < 4) return worn ? Action.CARRY : Action.EQUIP;
            allowed.add(Action.CANCEL_DELIVERY);
            if (sinceDelivery < 4) {
                allowed.addAll(EnumSet.of(Action.DAMAGE, Action.RELOAD));
                allowed.add(worn ? Action.CARRY : Action.EQUIP);
            }
        } else if (carryingToy) {
            if (!reloadedToy) return Action.RELOAD;
            if (!exercised.containsKey(Action.RETURN_TOY)) return Action.RETURN_TOY;
            allowed.addAll(EnumSet.of(Action.RETURN_TOY, Action.DAMAGE, Action.RELOAD));
        } else {
            if (!exercised.containsKey(Action.UNEQUIP) || !exercised.containsKey(Action.PUT_DOWN)) {
                return worn ? Action.CARRY : Action.EQUIP;
            }
            allowed.addAll(EnumSet.of(Action.ORDER, Action.DAMAGE, Action.RESCUE, Action.RELOAD, Action.START_DELIVERY));
            allowed.add(worn ? Action.CARRY : Action.EQUIP);
            if (sitting) allowed.add(Action.TRAVEL);
            allowed.addAll(EnumSet.of(Action.WEATHER, Action.THROW));
        }
        // Prefer completing action coverage once, then draw uniformly from the eligible transitions.
        var unseen = EnumSet.copyOf(allowed);
        unseen.removeAll(exercised.keySet());
        var choices = (unseen.isEmpty() ? allowed : unseen).toArray(Action[]::new);
        return choices[random.nextInt(choices.length)];
    }

    private void perform(Action next) {
        switch (next) {
            case EQUIP -> {
                swapChestWithHotbar();
                worn = true;
            }
            case CARRY -> {
                var dog = dog();
                approach(dog);
                var parcelBefore = CompanionNbt.save(dog).get("FrenchieParcel");
                h.assertTrue(OwnerMenu.perform(owner, dog, OwnerMenu.Action.CARRY) && dog.isRemoved(),
                        "Carry did not transfer the live dog into the equipped pack");
                packed = FrontpackAttachments.pack(owner).frenchieNBT().copy();
                h.assertTrue(Objects.equals(packed.get("FrenchieParcel"), parcelBefore),
                        "Packing changed the pending parcel");
                packedDelivery |= onDelivery;
            }
            case UNEQUIP -> {
                swapChestWithHotbar();
                worn = false;
                await("automatic release after unequip", 35, this::released);
            }
            case PUT_DOWN -> {
                h.assertTrue(OwnerMenu.respond(owner, id, OwnerMenu.Action.PUT_DOWN) == 1, "Put Down was refused");
                h.assertTrue(released(), "Put Down did not restore the live dog");
            }
            case TRAVEL -> {
                var before = owner.position();
                var stayed = packed == null ? dog().position() : null;
                var nearCorner = h.absoluteVec(new Vec3(2.5, 1, 2.5));
                var farCorner = h.absoluteVec(new Vec3(7.5, 1, 7.5));
                moveOwner(before.distanceToSqr(nearCorner) > before.distanceToSqr(farCorner) ? nearCorner : farCorner, 0);
                h.assertTrue(owner.distanceToSqr(before) > 9, "Travel did not move the owner to a different yard location");
                if (stayed == null) travelledPacked = true;
                if (stayed != null) {
                    await("owner travelling while dog remains seated", 15, () -> {
                        h.assertTrue(dog().position().distanceToSqr(stayed) < 1, "Seated dog moved when its owner travelled");
                        return now() >= deadline - 10;
                    });
                }
            }
            case ORDER -> {
                var dog = dog();
                approach(dog);
                var command = sitting ? OwnerMenu.Action.FOLLOW : OwnerMenu.Action.SIT;
                h.assertTrue(OwnerMenu.perform(owner, dog, command), "Owner command was refused: " + command);
                sitting = !sitting;
            }
            case WEATHER -> {
                await("prior thunder reaction expires", 620, () -> {
                    if (!dog().isFrightened()) thunder();
                    return false;
                });
            }
            case DAMAGE -> {
                var dog = dog();
                float before = dog.getHealth();
                damage(dog, false);
                h.assertTrue(dog.getHealth() == before && dog.hurtTime == 0, "Ordinary damage bypassed tamed immunity");
            }
            case RESCUE -> {
                var dog = dog();
                approach(dog);
                damage(dog, true);
                h.assertTrue(dog.isRemoved(), "Lethal damage did not take the companion through the rescue path");
                sitting = false;
                await("same dog restored from lethal damage", MAX_ACTION_TICKS,
                        () -> h.getLevel().getEntity(id) instanceof FrenchieEntity restored
                                && restored.getHealth() == restored.getMaxHealth() && restored.distanceToSqr(owner) < 36);
            }
            case RELOAD -> {
                var dog = dog();
                var restored = CompanionTravelTests.reload(h, dog);
                h.assertTrue(dog.isRemoved() && restored != dog, "Reload did not replace the original live instance");
                reloadedDelivery |= onDelivery;
                reloadedToy |= carryingToy;
            }
            case THROW -> await("ready to fetch a new throw", 650, () -> {
                // Let an earlier weather or damage reaction clear on its own before isolating the shot.
                var dog = dog();
                if (!dog.isFrightened() && !dog.respondingToWhistle() && dog.dangerReaction() == DangerReaction.NONE
                        && !owner.getCooldowns().isOnCooldown(toy)) beginThrow();
                return false;
            });
            case RETURN_TOY -> {
                var dog = dog();
                approach(dog);
                GameTestPlayers.interact(owner, dog, HAND);
                putAway(TOY_SLOT, toy);
                carryingToy = false;
            }
            case START_DELIVERY -> {
                var dog = dog();
                approach(dog);
                takeInHand(PARCEL_SLOT);
                FrenchieDeliveryGameTests.confirm(owner, recipient, dog);
                h.assertTrue(dog.isDelivering(), "Courier confirmation did not start a delivery");
                onDelivery = true;
                sitting = false;
                sinceDelivery = 0;
            }
            case CANCEL_DELIVERY -> {
                var dog = dog();
                approach(dog);
                h.assertTrue(OwnerMenu.perform(owner, dog, OwnerMenu.Action.CANCEL_JOB), "Cancel Job failed to collect the parcel");
                putAway(PARCEL_SLOT, parcel);
                onDelivery = false;
                sitting = true;
            }
        }
    }

    private boolean released() {
        if (FrontpackAttachments.pack(owner).hasCarriedFrenchie() || h.getLevel().getEntity(id) == null) return false;
        packed = null;
        h.assertTrue(dog().distanceToSqr(owner) < 36, "Front pack released the dog away from its current owner location");
        return true;
    }

    private void thunder() {
        //? if <26.3 {
        var lightning = EntityType.LIGHTNING_BOLT.create(h.getLevel(), EntitySpawnReason.COMMAND);
        //?} else {
        /*var lightning = EntityTypes.LIGHTNING_BOLT.create(h.getLevel(), EntitySpawnReason.COMMAND);
        *///?}
        h.assertTrue(lightning != null, "Could not create local lightning");
        lightning.setVisualOnly(true);
        lightning.setPos(h.absoluteVec(new Vec3(5.5, 2, 5.5)));
        h.assertTrue(h.getLevel().addFreshEntity(lightning), "Could not place local lightning");
        await("dog reacts to nearby thunder", 15, () -> dog().isFrightened());
    }

    private void damage(FrenchieEntity dog, boolean lethal) {
        var cause = lethal ? dog.damageSources().genericKill() : dog.damageSources().cactus();
        //? if >=26.1 {
        dog.hurtServer(h.getLevel(), cause, 1000);
        //?} else {
        /*dog.hurt(cause, 1000);
        *///?}
    }

    private void beginThrow() {
        var dog = dog();
        // Use the same short, downward shot geometry as CompanionTravelTests.fetch.
        dog.snapTo(h.absoluteVec(new Vec3(5.5, 1, 5.5)), 0, 0);
        dog.setDeltaMovement(Vec3.ZERO);
        dog.getNavigation().stop();
        moveOwner(h.absoluteVec(new Vec3(5.5, 1, 3.5)), 48);
        if (sitting) {
            h.assertTrue(OwnerMenu.perform(owner, dog, OwnerMenu.Action.FOLLOW), "Fetch setup could not release sit");
            sitting = false;
        }
        takeInHand(TOY_SLOT);
        ToyThrowTests.beginCharge(h, owner, HAND, toy);
        int charge = 4 + random.nextInt(3);
        history.add((completed + 1) + " charge toy for " + charge + " ticks");
        await("charge toy for " + charge + " ticks", 15, () -> {
            if (owner.getTicksUsingItem() < charge) return false;
            owner.releaseUsingItem();
            ToyThrowTests.launchedToy(h, yard, toy);
            await("toy pickup and return", 180, () -> {
                h.assertTrue(toyCount(dog) == 1, "Throw/fetch lost or duplicated the named toy");
                if (!ItemStack.matches(dog.getOffhandItem(), toy) || dog.distanceToSqr(owner) > 1.8 * 1.8) return false;
                carryingToy = true;
                return true;
            });
            return false;
        });
    }

    private void finishAction() {
        verify();
        if (onDelivery) sinceDelivery++;
        exercised.merge(action, 1, Integer::sum);
        completed++;
        history.add(completed + " end   " + action + " " + state());
    }

    private void verify() {
        var live = h.getLevel().getEntitiesOfClass(FrenchieEntity.class, yard, dog -> dog.isOwnedBy(owner));
        var attachment = FrontpackAttachments.pack(owner);
        h.assertTrue(attachment.hasCarriedFrenchie() == (packed != null) && !attachment.releasePending(),
                "Unexpected front-pack custody or stuck release");
        h.assertTrue(ItemStack.matches(worn ? owner.getItemBySlot(EquipmentSlot.CHEST) : owner.getInventory().getItem(PACK_SLOT), pack)
                        && owner.getInventory().countItem(pack.getItem()) == 1
                        && recipient.getInventory().countItem(pack.getItem()) == 0 && looseCount(pack.getItem()) == 0,
                "Expected exactly one original marked pack in the designated slot and nowhere else");
        h.assertTrue(owner.getMainHandItem().isEmpty(), "Action left an unexpected item in the owner's active hand");
        h.assertTrue(recipient.getInventory().countItem(Items.BUNDLE) == 0
                        && looseCount(Items.BUNDLE) == 0,
                "Parcel moved to an unintended recipient or dropped on the floor");
        h.assertTrue(ItemStack.matches(owner.getInventory().getItem(PARCEL_SLOT), onDelivery ? ItemStack.EMPTY : parcel)
                        && owner.getInventory().countItem(Items.BUNDLE) == (onDelivery ? 0 : 1),
                "Sender's parcel is missing, duplicated, or changed");
        if (!carryingToy) {
            h.assertTrue(ItemStack.matches(owner.getInventory().getItem(TOY_SLOT), toy)
                            && owner.getInventory().countItem(toy.getItem()) == 1 && looseCount(toy.getItem()) == 0,
                    "Owner's stowed toy is missing, duplicated, or changed");
        }
        if (packed != null) {
            h.assertTrue(live.isEmpty() && h.getLevel().getEntity(id) == null
                            && CompanionNbt.uuid(attachment.frenchieNBT(), "UUID").filter(id::equals).isPresent()
                            && CompanionNbt.uuid(attachment.frenchieNBT(), "Owner").filter(owner.getUUID()::equals).isPresent()
                            && attachment.frenchieNBT().equals(packed)
                            && attachment.frenchieNBT().contains("FrenchieParcel") == onDelivery,
                    "Packed dog changed identity, owner, or persistent cargo");
            return;
        }
        var dog = dog();
        h.assertTrue(live.size() == 1 && live.getFirst() == dog && dog.isAlive() && dog.isTame()
                        && dog.isOwnedBy(owner) && !dog.isPassenger(),
                "Expected one live, original Frenchie belonging to the same owner");
        h.assertTrue(dog.isOrderedToSit() == sitting, "The sit/follow order changed unexpectedly");
        h.assertTrue(dog.isDelivering() == onDelivery
                        && ItemStack.matches(dog.getParcel(), onDelivery ? parcel : ItemStack.EMPTY),
                "Courier's job state does not match its exact parcel");
        h.assertTrue(dog.hasCompanionJob() == onDelivery && dog.hasToyJob() == carryingToy,
                "Frenchie retained or lost a job unexpectedly");
        h.assertTrue(toyCount(dog) == 1 && (carryingToy ? ItemStack.matches(dog.getOffhandItem(), toy)
                        && owner.getInventory().getItem(TOY_SLOT).isEmpty() : dog.getOffhandItem().isEmpty()
                        && ItemStack.matches(owner.getInventory().getItem(TOY_SLOT), toy)),
                "The named toy's holder, count, or components changed");
    }

    private int toyCount(FrenchieEntity dog) {
        return owner.getInventory().countItem(toy.getItem())
                + dog.getOffhandItem().getCount()
                + looseCount(toy.getItem())
                + h.getLevel().getEntitiesOfClass(SqueakyToyProjectile.class, yard).stream()
                        .mapToInt(e -> e.getItem().getCount()).sum();
    }

    private int looseCount(Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, yard, e -> e.getItem().is(item)).stream()
                .mapToInt(e -> e.getItem().getCount()).sum();
    }

    private void takeInHand(int slot) {
        var inventory = owner.getInventory();
        h.assertTrue(owner.getMainHandItem().isEmpty() && !inventory.getItem(slot).isEmpty(), "Cannot move inventory slot " + slot + " to hand");
        owner.setItemInHand(HAND, inventory.getItem(slot));
        inventory.setItem(slot, ItemStack.EMPTY);
    }

    private void swapChestWithHotbar() {
        //? if >=26.1 {
        owner.inventoryMenu.clicked(InventoryMenu.ARMOR_SLOT_START + 1, PACK_SLOT, ContainerInput.SWAP, owner);
        //?} else {
        /*owner.inventoryMenu.clicked(InventoryMenu.ARMOR_SLOT_START + 1, PACK_SLOT, ClickType.SWAP, owner);
        *///?}
    }

    private void putAway(int slot, ItemStack stack) {
        var inventory = owner.getInventory();
        h.assertTrue(ItemStack.matches(owner.getMainHandItem(), stack) && inventory.getItem(slot).isEmpty(),
                "Handoff did not return the original unchanged stack: " + stack.getHoverName().getString());
        inventory.setItem(slot, owner.getMainHandItem());
        owner.setItemInHand(HAND, ItemStack.EMPTY);
    }

    private void approach(FrenchieEntity dog) {
        var relative = h.relativeVec(dog.position());
        double z = relative.z < 3 ? relative.z + 1.4 : relative.z - 1.4;
        moveOwner(h.absoluteVec(new Vec3(Mth.clamp(relative.x, 1.5, 8.5), 1, Mth.clamp(z, 1.5, 8.5))), 0);
    }

    private void moveOwner(Vec3 position, float pitch) {
        owner.snapTo(position, 0, pitch);
        owner.setDeltaMovement(Vec3.ZERO);
        owner.setOnGround(true);
    }

    private FrenchieEntity dog() {
        var entity = h.getLevel().getEntity(id);
        h.assertTrue(entity instanceof FrenchieEntity, "Original Frenchie is not live in the yard");
        return (FrenchieEntity) entity;
    }

    private long now() {
        return h.getLevel().getGameTime();
    }

    private void await(String description, int ticks, BooleanSupplier condition) {
        phase = description;
        deadline = now() + ticks;
        ready = condition;
    }

    private String state() {
        var entity = h.getLevel().getEntity(id);
        var dog = entity instanceof FrenchieEntity live ? live : null;
        var attachment = FrontpackAttachments.pack(owner);
        return "tick=" + now() + " owner=" + h.relativeVec(owner.position()) + " worn=" + worn
                + " packed=" + attachment.hasCarriedFrenchie() + " releasePending=" + attachment.releasePending()
                + " hand=" + owner.getMainHandItem() + " parcelInventory=" + owner.getInventory().getItem(PARCEL_SLOT)
                + (dog == null ? " dog=absent" : " dog=" + h.relativeVec(dog.position()) + " health=" + dog.getHealth()
                        + " sit=" + dog.isOrderedToSit() + " delivery=" + dog.isDelivering() + " parcel=" + dog.getParcel()
                        + " offhand=" + dog.getOffhandItem() + " play=" + dog.playPose() + " fear=" + dog.isFrightened());
    }

    private void logFailure() {
        if (failed) return;
        failed = true;
        LOGGER.error("Seeded Frenchie lifecycle failed seed={} steps={} completed={} dog={} phase={} state={}",
                seed, steps, completed, id, phase, state());
        for (String entry : history) LOGGER.error("Seeded Frenchie lifecycle history {}", entry);
    }

    private void disconnect() {
        CompanionTravelTests.disconnect(owner, recipient);
    }
}
