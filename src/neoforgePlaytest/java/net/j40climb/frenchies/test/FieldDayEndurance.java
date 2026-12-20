//? if <26.1 {
/*package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsInteraction;
import net.j40climb.frenchies.common.entity.frenchie.recall.FieldDayRoster;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

import static net.j40climb.frenchies.test.CreateLogisticsGameTests.*;

// Two owners share a pickup pile. Only the first server equips packs, assigns routes or creates dogs.
final class FieldDayEndurance {
    private static final BlockPos PILE = new BlockPos(-42, 63, 36);
    private static final BlockPos BARREL = new BlockPos(-30, 64, 36);
    private final ServerLevel level;
    private final Path root, samples;
    private final int phase, duration;
    private final Team first, second;
    private int ticks, deadline = 600, issued, started, lastDelivery, followDeadline, reunions;
    private boolean interrupt, reopening;
    private final boolean exerciseCatchUp;
    private int recoveryDeadline;
    private Vec3 returnPoint;
    private boolean exercised;

    FieldDayEndurance(ServerLevel level, Path root, int phase) throws IOException {
        this.level = level;
        this.root = root;
        this.phase = phase;
        exerciseCatchUp = phase == 2 && Files.exists(root.resolve("exercise-catch-up"));
        duration = Integer.parseInt(Files.readString(root.resolve("endurance-ticks")).trim());
        samples = root.resolve("phase-" + phase + ".csv");
        Files.writeString(samples, "tick,issued,entities,chunks,forced,tickets,mean_ms,p95_ms,max_ms\n");
        var mods = ModList.get();
        for (var id : new String[]{"minecraft", "neoforge", "frenchies", "create", "sophisticatedbackpacks",
                "sophisticatedcore", "waystones", "balm", "farmersdelight"}) {
            var info = mods.getModContainerById(id).orElseThrow().getModInfo();
            System.out.println("Field Day loaded " + id + " " + info.getVersion());
        }
        try {
            var jar = mods.getModFileById("create").getFile().getFilePath();
            var hash = MessageDigest.getInstance("SHA-512").digest(Files.readAllBytes(jar));
            check(HexFormat.of().formatHex(hash).equals(Files.readString(root.resolve("create-sha512")).trim()),
                    "Unexpected Create artifact " + jar);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        first = new Team(1, BARREL);
        second = new Team(2, BARREL.south(4));
        if (phase == 2) {
            issued = Integer.parseInt(Files.readString(root.resolve("issued")).trim());
            first.restore();
            second.restore();
            reopening = true;
        }
    }

    String tick() throws IOException {
        ticks++;
        if (ticks % 100 == 0) sample();
        if (ticks > deadline) throw new AssertionError("Stalled batch " + issued + " at tick " + ticks + ": " + first + ", " + second);
        if (started == 0) {
            if (!CourierTrips.entitiesReady(level, new ChunkPos(PILE))
                    || !CourierTrips.entitiesReady(level, new ChunkPos(BARREL))) return null;
            check(level.getBlockState(PILE).is(Blocks.GOLD_BLOCK) && level.getBlockState(BARREL).is(Blocks.BARREL),
                    "Missing Field Day stockpile");
            if (phase == 1) {
                check(level.isEmptyBlock(second.receiver), "Second lane obstructed");
                level.setBlockAndUpdate(second.receiver, Blocks.BARREL.defaultBlockState());
                first.setup();
                second.setup();
            } else if (first.dog() == null || second.dog() == null
                    || level.getEntity(first.companion) == null || level.getEntity(second.companion) == null) return null;
            started = ticks;
        }

        int looseA = 0, looseB = 0, dogs = 0;
        for (var entity : level.getAllEntities()) {
            if (entity instanceof FrenchieEntity dog && (dog.isOwnedBy(first.owner) || dog.isOwnedBy(second.owner))) dogs++;
            if (entity instanceof ItemEntity item) {
                var stack = item.getItem();
                check(!stack.is(ModItems.GOLD_BACKPACK.get()), "Dropped pack");
                if (stack.is(Items.COPPER_INGOT)) {
                    if (ItemStack.isSameItemSameComponents(stack, first.copper)) looseA += stack.getCount();
                    else if (ItemStack.isSameItemSameComponents(stack, second.copper)) looseB += stack.getCount();
                    else throw new AssertionError("Unexpected copper drop " + stack);
                }
            }
        }
        var follower = (FrenchieEntity) level.getEntity(second.companion);
        boolean inTransit = follower == null;
        verifyFollowerCustody(inTransit);
        if (inTransit && reopening && recoveryDeadline == 0) {
            recoveryDeadline = ticks + 200;
            System.out.println("Field Day catch-up would fail previous check: Unexpected owned dog count " + dogs
                    + " at tick " + ticks + " dog=" + second.companion);
        }
        check(!inTransit || reopening || followDeadline != 0 && ticks <= followDeadline,
                "Unexpected follower absence at tick " + ticks);
        check(dogs == (inTransit ? 3 : 4), "Unexpected owned dog count " + dogs + " at tick " + ticks);
        int a = first.verify(false), b = second.verify(inTransit);
        check(a + looseA == issued && b + looseB == issued, "Missing or duplicated copper in batch " + issued);
        if (reopening) {
            if (ticks == started) {
                check(first.carrying() && second.carrying(), "Lost pending cargo on reload");
                second.toggle(first);
            }
            check(first.carrying(), "Paused route delivered early");
            if (!restartFollowerReady(follower)) return null;
            if (b != issued || second.carrying() || ticks - started < 60) return null;
            first.toggle(first);
            reopening = false;
            return null;
        }
        if (interrupt) {
            if (first.carrying() && !first.paused) {
                second.toggle(first);
                first.toggle(first);
            }
            if (second.carrying() && !second.paused) second.toggle(second);
            if (!first.paused || !second.paused) return null;
            second.toggle(second);
            first.verify(false);
            second.verify(false);
            Files.writeString(root.resolve("issued"), Integer.toString(issued));
            return "PASS saved batch " + issued + " in flight after " + ticks + " ticks, first paused, second active, reunions=" + reunions;
        }
        if (followDeadline != 0) {
            if (inTransit) return null;
            if (ticks > followDeadline) throw new AssertionError("Follower stalled " + followState(follower));
            if ((followDeadline - ticks) % 50 == 0) System.out.println("Field Day waiting " + followState(follower));
            if (follower.distanceTo(second.owner) <= 7) {
                reunions++;
                followDeadline = 0;
            }
        }
        if (looseA + looseB > 0 || first.carrying() || second.carrying() || followDeadline != 0) return null;
        check(a == issued && b == issued, "Unequal deliveries");
        if (phase == 2 && ticks - started >= duration) {
            if (lastDelivery == 0) lastDelivery = ticks;
            if (ticks - lastDelivery < 100) return null;
            return "PASS " + ticks + " ticks, " + issued + " deliveries per route, four original dogs and both packs, reunions=" + reunions;
        }
        interrupt = phase == 1 && ticks - started >= duration;
        if (!interrupt && (reunions == 0 || issued % 3 == 0)) {
            // Simulate a departing owner. Leave both companions untouched while the worker is on its route.
            // Follow starts at 18 blocks. Free roaming between batches can put the dog
            // midway between two stops, or closer to the next stop than to its owner.
            var stop = java.util.stream.Stream.of(
                    new Vec3(-49.5, 64, 29.5), new Vec3(-20.5, 64, 29.5),
                    new Vec3(-49.5, 64, 58.5), new Vec3(-20.5, 64, 58.5))
                    .filter(point -> second.owner.distanceToSqr(point) >= 18 * 18)
                    .max(java.util.Comparator.comparingDouble(point -> follower.distanceToSqr(point))).orElseThrow();
            check(follower.distanceToSqr(stop) >= 20 * 20, "Departure would not trigger Follow");
            second.owner.moveTo(stop, 0, 0);
            followDeadline = ticks + 200;
            System.out.println("Field Day departure " + followState(follower));
        }
        issued++;
        deadline = ticks + 600;
        first.drop();
        second.drop();
        return null;
    }

    private void verifyFollowerCustody(boolean absent) {
        var dogs = FieldDayRoster.dogs(level);
        var id = second.companion;
        var entry = dogs.getCompound(id.toString());
        var saved = entry.getCompound("dog");
        for (var key : dogs.getAllKeys()) {
            var other = dogs.getCompound(key).getCompound("dog");
            check(key.equals(id.toString()) || !other.hasUUID("UUID") || !id.equals(other.getUUID("UUID")),
                    "Duplicate saved follower " + id + " under " + key);
        }
        if (absent) {
            check(CourierTrips.findLoaded(level, id) == null && "CATCHING_UP".equals(entry.getString("state"))
                    && second.owner.getUUID().equals(entry.getUUID("owner")) && id.equals(saved.getUUID("UUID"))
                    && second.owner.getUUID().equals(saved.getUUID("Owner")),
                    "Missing or invalid catch-up custody for " + id + " at tick " + ticks);
        } else {
            check(!entry.contains("dog"), "Live follower also saved " + id + " at tick " + ticks);
        }
    }

    private boolean restartFollowerReady(FrenchieEntity follower) {
        if (returnPoint != null) {
            // Both listeners run on ServerTickEvent.Post. The roster may still be about to scan this tick.
            if (follower != null && level.getGameTime() % 40 == 0) return false;
            check(follower == null, "Controlled departure did not exercise roster catch-up");
            second.owner.moveTo(returnPoint, 0, 0);
            returnPoint = null;
            exercised = true;
        }
        if (recoveryDeadline != 0) {
            check(ticks <= recoveryDeadline, "Restart follower stalled " + second.companion + " at tick " + ticks);
            if (follower == null || follower.distanceTo(second.owner) > 7) return false;
            recoveryDeadline = 0;
            System.out.println((exercised ? "Field Day exercised catch-up reunion " : "Field Day automatic reunion ")
                    + second.companion + " at tick " + ticks);
        }
        if (exerciseCatchUp && !exercised) {
            // Step beyond the two-chunk follow radius for one roster scan. Never touch the dog or its record.
            if (level.getGameTime() % 40 == 39) {
                returnPoint = second.owner.position();
                second.owner.moveTo(follower.position().add(64, 0, 0), 0, 0);
            }
            return false;
        }
        return true;
    }

    private String followState(FrenchieEntity dog) {
        var owner = second.owner;
        var goals = dog.goalSelector.getAvailableGoals().stream().filter(goal -> goal.isRunning())
                .map(goal -> goal.getGoal().getClass().getName()).toList();
        return "phase=" + phase + " tick=" + ticks + " issued=" + issued + " reunions=" + reunions
                + " owner=" + owner.position() + " connected=" + owner.connection.getConnection().isConnected()
                + " online=" + (level.getServer().getPlayerList().getPlayer(owner.getUUID()) == owner)
                + " alive=" + owner.isAlive() + " grounded=" + owner.onGround() + " spectator=" + owner.isSpectator()
                + " floor=" + level.getBlockState(owner.blockPosition().below())
                + " dog=" + dog.getUUID() + " at=" + dog.position() + " ageTicks=" + dog.tickCount
                + " ticking=" + level.isPositionEntityTicking(dog.blockPosition())
                + " floor=" + level.getBlockState(dog.blockPosition().below())
                + " ownerResolved=" + (dog.getOwner() == owner) + " unableToFollow=" + dog.unableToMoveToOwner()
                + " noAI=" + dog.isNoAi() + " grounded=" + dog.onGround() + " asleep=" + dog.isFrenchieSleeping()
                + " sitting=" + dog.isOrderedToSit() + " stay=" + dog.isStayingAtPetBed() + " pose=" + dog.playPose()
                + " job=" + dog.hasCompanionJob() + " pathDone=" + dog.getNavigation().isDone() + " goals=" + goals;
    }

    private final class Team {
        final int number;
        final BlockPos receiver;
        final ServerPlayer owner;
        final Path manifest;
        final ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        UUID worker, companion;
        ItemStack pack, contents, upgrade;
        boolean paused;

        Team(int number, BlockPos receiver) {
            this.number = number;
            this.receiver = receiver;
            manifest = root.resolve("team-" + number + ".nbt");
            String name = "YardOwner" + number;
            copper.set(DataComponents.CUSTOM_NAME, Component.literal(name));
            owner = CargoRestartServer.connect(level, UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)), name);
            if (phase == 1) {
                owner.setGameMode(GameType.SURVIVAL);
                owner.moveTo(Vec3.atBottomCenterOf(PILE.above().offset(1, 0, number == 1 ? -3 : 3)), 0, 0);
            }
        }

        FrenchieEntity spawn(BlockPos pos) {
            var dog = FrenchieRegistry.FRENCHIE.get().spawn(level, pos, MobSpawnType.COMMAND);
            dog.tame(owner);
            return dog;
        }

        void setup() throws IOException {
            var buddy = spawn(owner.blockPosition().east());
            companion = buddy.getUUID();
            if (number == 1) click(owner, buddy);
            var dog = spawn(PILE.above().offset(0, 0, number == 1 ? -1 : 1));
            worker = dog.getUUID();
            var bag = SophisticatedBackpackGameTests.packedBag();
            pack = bag.expected();
            contents = bag.contents();
            upgrade = bag.upgrade();
            var tag = new CompoundTag();
            tag.putUUID("Worker", worker);
            tag.putUUID("Companion", companion);
            tag.put("Pack", pack.save(level.registryAccess()));
            tag.put("Contents", contents.save(level.registryAccess()));
            tag.put("Upgrade", upgrade.save(level.registryAccess()));
            NbtIo.write(tag, manifest);
            owner.setItemInHand(InteractionHand.MAIN_HAND, bag.stack());
            click(owner, dog);
            check(owner.getMainHandItem().isEmpty(), "Backpack was not consumed");
            startSetup(owner, dog);
            owner.setShiftKeyDown(false);
            select(owner, PILE, Direction.UP);
            var origin = owner.position();
            owner.moveTo(Vec3.atBottomCenterOf(receiver.west(2)), 0, 0);
            select(owner, receiver, Direction.WEST);
            owner.moveTo(origin, 0, 0);
            click(owner, dog);
        }

        void restore() throws IOException {
            var tag = NbtIo.read(manifest);
            worker = tag.getUUID("Worker");
            companion = tag.getUUID("Companion");
            pack = ItemStack.parseOptional(level.registryAccess(), tag.getCompound("Pack"));
            contents = ItemStack.parseOptional(level.registryAccess(), tag.getCompound("Contents"));
            upgrade = ItemStack.parseOptional(level.registryAccess(), tag.getCompound("Upgrade"));
            paused = number == 1;
        }

        FrenchieEntity dog() { return (FrenchieEntity) level.getEntity(worker); }
        boolean carrying() { return !dog().logistics().cargo().isEmpty(); }

        void drop() {
            spawnDrop(level, Vec3.atBottomCenterOf(PILE.above()), copper).setTarget(owner.getUUID());
        }

        void toggle(Team target) {
            var dog = target.dog();
            check(LogisticsInteraction.wrench(owner.getMainHandItem()), "Missing Create wrench for team " + number);
            var origin = owner.position();
            owner.moveTo(dog.position().add(0, 0, -2), 0, 0);
            owner.setShiftKeyDown(true);
            click(owner, dog);
            owner.setShiftKeyDown(false);
            owner.moveTo(origin, 0, 0);
            if (target == this) paused = !paused;
            check(dog.logistics().paused() == target.paused, "Unexpected wrench response from team " + target.number);
        }

        int verify(boolean companionInTransit) {
            var dog = dog();
            var buddy = (FrenchieEntity) level.getEntity(companion);
            check(dog != null && dog.isOwnedBy(owner) && !dog.isOrderedToSit(), "Lost worker or owner " + number);
            if (buddy == null) {
                check(companionInTransit, "Lost companion " + companion + " at tick " + ticks);
            } else {
                check(buddy.isOwnedBy(owner) && buddy.isOrderedToSit() == (number == 1)
                        && buddy.backpack().wornStack().isEmpty() && buddy.logistics().cargo().isEmpty()
                        && !buddy.getMouthItem().is(Items.COPPER_INGOT), "Companion changed " + number);
            }
            var job = dog.logistics();
            check(GlobalPos.of(level.dimension(), PILE).equals(job.pickup())
                    && GlobalPos.of(level.dimension(), receiver).equals(job.destination())
                    && job.paused() == paused && dog.isLogisticsWorking() != paused, "Changed route " + number);
            check(carrying() ? ItemStack.matches(job.cargo(), copper) && ItemStack.matches(dog.getMouthItem(), copper)
                            : !dog.getMouthItem().is(Items.COPPER_INGOT),
                    "Wrong cargo " + number);
            for (var pet : new FrenchieEntity[]{dog, buddy}) {
                if (pet == null) continue;
                for (var item : pet.getAllSlots()) {
                    check(!item.is(Items.COPPER_INGOT) && !item.is(ModItems.GOLD_BACKPACK.get()), "Unexpected equipment");
                }
            }
            var inventory = owner.getInventory();
            check(owner.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
                    && inventory.countItem(Items.COPPER_INGOT) == 0 && inventory.countItem(ModItems.GOLD_BACKPACK.get()) == 0,
                    "Owner gained cargo or pack " + number);
            var worn = dog.backpack().wornStack();
            check(ItemStack.matches(pack, worn), "Changed backpack identity " + number);
            var wrapper = BackpackWrapper.fromStack(worn);
            var storage = wrapper.getInventoryHandler();
            check(ItemStack.matches(storage.getStackInSlot(0), contents)
                    && ItemStack.matches(wrapper.getUpgradeHandler().getStackInSlot(0), upgrade), "Changed pack contents " + number);
            for (int i = 1; i < storage.getSlots(); i++) check(storage.getStackInSlot(i).isEmpty(), "Unexpected pack item");
            var barrel = (Container) level.getBlockEntity(receiver);
            int count = 0;
            for (int i = 0; i < barrel.getContainerSize(); i++) {
                var stack = barrel.getItem(i);
                if (stack.isEmpty()) continue;
                check(ItemStack.isSameItemSameComponents(stack, copper), "Foreign item in receiver " + number);
                count += stack.getCount();
            }
            return count + job.cargo().getCount();
        }

        public String toString() {
            return worker == null || dog() == null ? "missing dog" : worker + " at " + dog().position() + " cargo=" + carrying();
        }
    }

    // Read the actual DistanceManager ticket sets. Persistent /forceload entries alone miss transient tickets.
    private void sample() throws IOException {
        int tickets = 0, entities = 0;
        var chunks = level.getChunkSource();
        for (var ignored : level.getAllEntities()) entities++;
        try {
            var field = DistanceManager.class.getDeclaredField("tickets");
            field.setAccessible(true);
            var map = (Map<?, ?>) field.get(chunks.chunkMap.getDistanceManager());
            for (var set : map.values()) tickets += ((Collection<?>) set).size();
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot sample 1.21.1 tickets", error);
        }
        var times = level.getServer().getTickTimesNanos().clone();
        Arrays.sort(times);
        Files.writeString(samples, ticks + "," + issued + "," + entities + "," + chunks.getLoadedChunksCount()
                + "," + level.getForcedChunks().size() + "," + tickets + "," + Arrays.stream(times).average().orElseThrow() / 1e6
                + "," + times[94] / 1e6 + "," + times[99] / 1e6 + "\n", StandardOpenOption.APPEND);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
*///?}
