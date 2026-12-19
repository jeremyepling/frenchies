package net.j40climb.frenchies.common.entity.frenchie.recall;

import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.common.entity.frenchie.travel.CompanionTravel;
import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryGoal;
import net.j40climb.frenchies.common.entity.frenchie.reaction.FrenchieAwareness;
import net.j40climb.frenchies.common.entity.frenchie.travel.DeathTrackingGoal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackData;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Live dogs have only a locator here. Only a dismissed dog or one awaiting safe arrival has an entity save here. */
public final class CompanionRoster extends SavedData {
    private enum State { ACTIVE, CALLING, CATCHING_UP, APPROACHING, DISMISSING, DISMISSED, RETURNING, RESCUING }

    private static final class Entry {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("owner").forGetter(e -> e.owner),
                Codec.STRING.fieldOf("name").forGetter(e -> e.name),
                GlobalPos.CODEC.fieldOf("location").forGetter(e -> e.location),
                Codec.BOOL.fieldOf("following").forGetter(e -> e.following),
                Codec.STRING.xmap(State::valueOf, State::name).fieldOf("state").forGetter(e -> e.state),
                Codec.LONG.fieldOf("due").forGetter(e -> e.due),
                CompoundTag.CODEC.optionalFieldOf("dog").forGetter(e -> Optional.ofNullable(e.saved)),
                // Keep the original save key. Both Sit and bed Stay now survive owner respawn.
                Codec.BOOL.optionalFieldOf("bed_stay", false).forGetter(e -> e.holdingPosition)
        ).apply(i, Entry::new));

        final UUID owner;
        String name;
        GlobalPos location;
        boolean following;
        boolean holdingPosition;
        State state;
        long due;
        @Nullable CompoundTag saved;
        boolean warned;

        Entry(UUID owner, String name, GlobalPos location, boolean following, State state, long due, Optional<CompoundTag> saved, boolean holdingPosition) {
            this.holdingPosition = holdingPosition;
            this.owner = owner;
            this.name = name;
            this.location = location;
            this.following = following;
            this.state = state;
            this.due = due;
            this.saved = saved.orElse(null);
        }
    }

    private static final SavedDataType<CompanionRoster> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "companions"),
            () -> new CompanionRoster(Map.of(), Map.of(), List.of()), RecordCodecBuilder.create(i -> i.group(
                    Codec.unboundedMap(UUIDUtil.STRING_CODEC, Entry.CODEC).fieldOf("dogs").forGetter(r -> r.dogs),
                    Codec.unboundedMap(UUIDUtil.STRING_CODEC, UUIDUtil.CODEC).fieldOf("selected").forGetter(r -> r.selected),
                    Codec.STRING.listOf().optionalFieldOf("indexed", List.of()).forGetter(r -> List.copyOf(r.indexed))
            ).apply(i, CompanionRoster::new)), null);

    //? if <26.1 {
    /*@Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        return TYPE.write(this, tag, registries);
    }
    *///?}

    private final Map<UUID, Entry> dogs;
    private final Map<UUID, UUID> selected;

    private final Set<String> indexed;
    int scansInProgress;

    private CompanionRoster(Map<UUID, Entry> dogs, Map<UUID, UUID> selected, List<String> indexed) {
        this.indexed = new HashSet<>(indexed);
        this.dogs = new HashMap<>(dogs);
        this.selected = new HashMap<>(selected);
    }

    boolean indexed(ServerLevel level) {
        return indexed.contains(level.dimension().identifier().toString());
    }

    void finishedIndex(ServerLevel level, boolean complete) {
        scansInProgress--;
        if (complete && indexed.add(level.dimension().identifier().toString())) setDirty();
    }

    void indexLegacy(UUID id, UUID owner, String name, GlobalPos pos, boolean following, boolean holdingPosition) {
        if (!dogs.containsKey(id)) register(id, owner, name, pos, following).holdingPosition = holdingPosition;
    }

    static CompanionRoster get(ServerLevel level) {
        return level.getServer().getDataStorage().computeIfAbsent(TYPE);
    }

    private Entry register(UUID id, UUID owner, String name, GlobalPos pos, boolean following) {
        var e = dogs.get(id);
        if (e == null || !owner.equals(e.owner)) {
            if (e != null) selected.remove(e.owner, id);
            e = new Entry(owner, name, pos, following, State.ACTIVE, 0, Optional.empty(), false);
            dogs.put(id, e);
            selected.putIfAbsent(owner, id);
            setDirty();
        }
        return e;
    }

    public static void track(FrenchieEntity dog) {
        if (dog.getOwnerReference() == null || !(dog.level() instanceof ServerLevel level)) return;
        var roster = get(level);
        UUID owner = dog.getOwnerReference().getUUID();
        var e = roster.dogs.get(dog.getUUID());
        boolean following = CompanionOrders.of(dog).canCatchUp();
        if (e == null || !e.owner.equals(owner)) {
            e = roster.register(dog.getUUID(), owner, dog.getName().getString(), GlobalPos.of(level.dimension(), dog.blockPosition()), following);
        }
        if (!following && e.state == State.CATCHING_UP && e.saved == null) {
            e.state = State.ACTIVE;
            roster.setDirty();
        }
        boolean waiting = dog.isOrderedToSit() || dog.isStayingAtPetBed();
        if (e.holdingPosition != waiting) {
            e.holdingPosition = waiting;
            roster.setDirty();
        }
        if (e.following != following || !e.location.dimension().equals(level.dimension())
                || !ChunkPos.containing(e.location.pos()).equals(dog.chunkPosition())) {
            e.location = GlobalPos.of(level.dimension(), dog.blockPosition());
            e.following = following;
            roster.setDirty();
        }
    }

    public static void renamed(FrenchieEntity dog) {
        if (!(dog.level() instanceof ServerLevel level) || dog.getOwnerReference() == null) return;
        var roster = get(level);
        var entry = roster.dogs.get(dog.getUUID());
        if (entry == null) return;
        String name = dog.getName().getString();
        if (entry.name.equals(name)) return;
        entry.name = name;
        roster.setDirty();
        var owner = level.getServer().getPlayerList().getPlayer(entry.owner);
        if (owner != null && dog.getUUID().equals(roster.selected.get(entry.owner))) {
            roster.refreshWhistles(owner);
        }
    }

    /** Only an accepted replacement ends a pending call. The greeting timer is transient across reloads. */
    public static void cancelApproach(FrenchieEntity dog) {
        if (!(dog.level() instanceof ServerLevel level)) return;
        var roster = level.getServer().getDataStorage().get(TYPE);
        if (roster == null) return;
        var entry = roster.dogs.get(dog.getUUID());
        if (entry != null && entry.state == State.APPROACHING) {
            entry.state = State.ACTIVE;
            roster.setDirty();
        }
    }

    public static void packing(FrenchieEntity dog) {
        track(dog);
        var roster = get((ServerLevel) dog.level());
        var entry = roster.dogs.get(dog.getUUID());
        if (entry != null) {
            entry.following = false;
            // A new deliberate pack order supersedes a previous walk toward the player.
            if (entry.state == State.APPROACHING || entry.state == State.CATCHING_UP) entry.state = State.ACTIVE;
            roster.setDirty();
        }
    }

    public static void leave(Entity entity, ServerLevel level) {
        if (!(entity instanceof FrenchieEntity dog)) return;
        if (dog.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK && dog.isTame()) track(dog);
        if (dog.getRemovalReason() == Entity.RemovalReason.KILLED && dog.getOwnerReference() != null) {
            var roster = get(level);
            roster.dogs.remove(dog.getUUID());
            roster.selected.remove(dog.getOwnerReference().getUUID(), dog.getUUID());
            roster.setDirty();
        }
    }

    public void indexStored(ServerPlayer owner, CompoundTag tag, GlobalPos pos) {
        var id = CompanionNbt.uuid(tag, "UUID");
        if (id.isEmpty() || dogs.containsKey(id.get()) || !ownedTag(tag, owner.getUUID())) return;
        String name = CompanionNbt.customName(tag, owner.registryAccess()).orElse(FrenchieRegistry.FRENCHIE.get().getDescription()).getString();
        register(id.get(), owner.getUUID(), name, pos, false);
    }

    public void indexStop(ServerPlayer owner, UUID dog, GlobalPos pos) {
        register(dog, owner.getUUID(), FrenchieRegistry.FRENCHIE.get().getDescription().getString(), pos, false);
    }

    private static boolean ownedTag(CompoundTag tag, UUID owner) {
        return CompanionNbt.uuid(tag, "Owner").filter(owner::equals).isPresent();
    }

    /** Import older frontpacks, courier trips and waiting stops without creating a second dog. */
    private static CompanionRoster discover(ServerPlayer owner) {
        var roster = get(owner.level());
        var pack = FrontpackAttachments.packOrNull(owner);
        if (pack != null && pack.hasCarriedFrenchie()) roster.indexStored(owner, pack.frenchieNBT(),
                GlobalPos.of(owner.level().dimension(), owner.blockPosition()));
        CourierTrips.index(owner, roster);
        if (!roster.selected.containsKey(owner.getUUID())) {
            for (var level : owner.level().getServer().getAllLevels()) {
                for (var dog : level.getEntities(FrenchieRegistry.FRENCHIE.get(), d -> ownedBy(d, owner.getUUID()))) track(dog);
            }
            roster.dogs.entrySet().stream().filter(e -> e.getValue().owner.equals(owner.getUUID()))
                    .map(Map.Entry::getKey).min(UUID::compareTo).ifPresent(id -> {
                        if (roster.selected.putIfAbsent(owner.getUUID(), id) == null) roster.setDirty();
                    });
        }
        return roster;
    }

    public static void tamed(ServerPlayer owner, FrenchieEntity dog) {
        tamed(owner, dog, InteractionHand.MAIN_HAND);
    }

    public static void tamed(ServerPlayer owner, FrenchieEntity dog, InteractionHand hand) {
        var roster = discover(owner);
        track(dog);
        roster.giveWhistle(owner, hand);
    }

    public static int replaceWhistle(ServerPlayer owner) {
        var roster = discover(owner);
        if (!roster.selected.containsKey(owner.getUUID())) {
            tell(owner, roster.scansInProgress > 0 ? "indexing" : "none");
            return 0;
        }
        return roster.giveWhistle(owner, InteractionHand.MAIN_HAND);
    }

    private int giveWhistle(ServerPlayer owner, InteractionHand hand) {
        var item = FrenchieRegistry.FRENCHIE_WHISTLE.get();
        if (refreshWhistles(owner)) {
            tell(owner, "have");
            return 1;
        }
        var whistle = new ItemStack(item);
        nameWhistle(owner, whistle);
        int slot = owner.getInventory().getFreeSlot();
        if (slot >= 0) {
            owner.getInventory().setItem(slot, whistle);
        } else if (hand == InteractionHand.OFF_HAND && owner.getOffhandItem().isEmpty()) {
            owner.setItemInHand(hand, whistle);
        } else {
            tell(owner, "make_room");
            return 0;
        }
        tell(owner, "received");
        return 1;
    }

    private boolean refreshWhistles(ServerPlayer owner) {
        var inventory = owner.getInventory();
        boolean found = false;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (stack.is(FrenchieRegistry.FRENCHIE_WHISTLE.get())) {
                nameWhistle(owner, stack);
                found = true;
            }
        }
        return found;
    }

    public static void refreshWhistle(ServerPlayer owner, ItemStack whistle) {
        get(owner.level()).nameWhistle(owner, whistle);
    }

    private void nameWhistle(ServerPlayer owner, ItemStack whistle) {
        var dog = dogs.get(selected.get(owner.getUUID()));
        Component name = dog == null
                ? Component.translatable("item.frenchies.frenchie_whistle")
                : Component.translatable("item.frenchies.frenchie_whistle.named", dog.name);
        if (!name.equals(whistle.get(DataComponents.ITEM_NAME))) whistle.set(DataComponents.ITEM_NAME, name);
    }

    public static boolean select(ServerPlayer owner, UUID id) {
        var roster = discover(owner);
        var e = roster.dogs.get(id);
        if (e == null || !e.owner.equals(owner.getUUID())) {
            tell(owner, "none");
            return false;
        }
        roster.selected.put(owner.getUUID(), id);
        roster.refreshWhistles(owner);
        roster.setDirty();
        tell(owner, "selected", e.name);
        return true;
    }

    public static int list(ServerPlayer owner) {
        var roster = discover(owner);
        var entries = roster.dogs.entrySet().stream().filter(e -> e.getValue().owner.equals(owner.getUUID()))
                .sorted(Comparator.comparing((Map.Entry<UUID, Entry> e) -> e.getValue().name).thenComparing(Map.Entry::getKey)).toList();
        if (entries.isEmpty()) tell(owner, roster.scansInProgress > 0 ? "indexing" : "none");
        else owner.sendSystemMessage(Component.translatable("frenchie.frenchies.whistle.choose"));
        for (var row : entries) {
            UUID id = row.getKey();
            boolean current = id.equals(roster.selected.get(owner.getUUID()));
            owner.sendSystemMessage(Component.literal((current ? "âœ“ " : "") + row.getValue().name + " Â· " + id.toString().substring(0, 8))
                    .withStyle(style -> style.withColor(current ? ChatFormatting.GREEN : ChatFormatting.AQUA)
                            .withUnderlined(true).withClickEvent(new ClickEvent.RunCommand("/frenchie select " + id))));
        }
        return entries.size();
    }

    private static boolean ownedBy(FrenchieEntity dog, UUID owner) {
        return dog.isTame() && dog.isAlive() && dog.getOwnerReference() != null && dog.getOwnerReference().getUUID().equals(owner);
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        CompanionMessages.overlay(player, Component.translatable("frenchie.frenchies.whistle." + key, args));
    }

    public static @Nullable FrenchieEntity selectedNearby(ServerPlayer owner, BlockPos pos, int range) {
        var roster = discover(owner);
        var id = roster.selected.get(owner.getUUID());
        if (id != null && owner.level().getEntity(id) instanceof FrenchieEntity dog
                && dog.isAlive() && dog.isTame() && dog.isOwnedBy(owner)
                && Vec3.atCenterOf(pos).distanceToSqr(dog.position()) <= range * range) {
            return dog;
        }
        return null;
    }

    public static void whistle(ServerPlayer owner, boolean dismiss) {
        if (!DeliveryGoal.available(owner)) return;
        var roster = discover(owner);
        UUID id = roster.selected.get(owner.getUUID());
        var e = roster.dogs.get(id);
        if (e == null || !e.owner.equals(owner.getUUID())) {
            tell(owner, roster.scansInProgress > 0 ? "indexing" : "none");
            return;
        }
        if (dismiss && e.state == State.DISMISSING || !dismiss && (e.state == State.CALLING
                || e.state == State.APPROACHING || e.state == State.RETURNING)) return;
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(),
                SoundSource.PLAYERS, 0.65f, dismiss ? 1.15f : 1.75f);
        tell(owner, dismiss ? "dismiss" : "call", e.name);
        if (dismiss && e.state == State.DISMISSED) return;
        long now = owner.level().getServer().overworld().getGameTime();
        e.state = dismiss ? State.DISMISSING : State.CALLING;
        DeathTrackingGoal.clearSavedMap(e.saved);
        e.due = now;
        e.warned = false;
        roster.setDirty();
        roster.process(owner.level().getServer(), owner, id, e, now);
    }

    public static void respawn(ServerPlayer owner) {
        var roster = discover(owner);
        var pack = FrontpackAttachments.packOrNull(owner);
        UUID packedId = pack != null && pack.hasCarriedFrenchie()
                ? CompanionNbt.uuid(pack.frenchieNBT(), "UUID").orElse(null) : null;
        for (var row : roster.dogs.entrySet()) {
            // A packed companion has already rejoined the respawned owner, including its paused job.
            if (row.getKey().equals(packedId)) continue;
            var e = row.getValue();
            if (!e.holdingPosition && e.state != State.RESCUING && e.owner.equals(owner.getUUID()) && e.state != State.DISMISSED && e.state != State.DISMISSING) {
                e.state = State.CALLING;
                DeathTrackingGoal.clearSavedMap(e.saved);
                e.due = 0;
                e.warned = false;
                roster.setDirty();
            }
        }
    }

    public static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        if (now % 5 != 0) return;
        var roster = server.getDataStorage().get(TYPE);
        if (roster == null) return;
        for (var row : List.copyOf(roster.dogs.entrySet())) {
            var e = row.getValue();
            if (e.state == State.DISMISSED || e.state == State.ACTIVE && (!e.following || now % 40 != 0)) continue;
            if (e.state == State.RESCUING) {
                if (now >= e.due) roster.rescueAtBed(server, row.getKey(), e, now);
                continue;
            }
            var owner = server.getPlayerList().getPlayer(e.owner);
            if (!DeliveryGoal.available(owner) && e.state != State.DISMISSING) continue;
            if (e.state == State.ACTIVE) {
                // A loaded chunk can stop ticking entities even two chunks from the owner.
                // Let nearby dogs follow on foot only while their AI can actually run.
                if (e.location.dimension().equals(owner.level().dimension())) {
                    var source = ChunkPos.containing(e.location.pos());
                    if (source.getChessboardDistance(owner.chunkPosition()) <= 2) {
                        var level = (ServerLevel) owner.level();
                        if (CourierTrips.entitiesReady(level, source)) continue;
                        // A resting follower may already be beside the owner at a chunk boundary.
                        if (level.getEntity(row.getKey()) instanceof FrenchieEntity dog
                                && dog.distanceTo(owner) < FrenchieEntity.FOLLOW_START_DISTANCE) continue;
                    }
                }
                e.state = State.CATCHING_UP;
                e.due = now;
                roster.setDirty();
            }
            roster.process(server, owner, row.getKey(), e, now);
        }
    }

    private void process(MinecraftServer server, @Nullable ServerPlayer owner, UUID id, Entry e, long now) {
        // A dismissal requested before logout only needs the source endpoint to finish.
        if (owner == null && e.state != State.DISMISSING) return;
        boolean catchingUp = e.state == State.CATCHING_UP;
        if (e.state == State.RETURNING || catchingUp && e.saved != null) {
            if (now >= e.due) arrive(owner, id, e, now);
            return;
        }
        var live = CourierTrips.findLoaded(server.overworld(), id);
        if (live instanceof FrenchieEntity dog && ownedBy(dog, e.owner)) {
            // The roster can be stale until a loaded dog has ticked. Never undo a new order or dismount a passenger.
            if (catchingUp && !CompanionOrders.of(dog).canCatchUp()) {
                e.state = State.ACTIVE;
                e.following = false;
                setDirty();
                return;
            }
            if (e.state == State.APPROACHING) {
                // A new order or restraint can end the walk before its teleport deadline.
                if (dog.isPassenger() || dog.mayBeLeashed()
                        || dog.isOrderedToSit() || dog.hasCompanionJob()
                        || dog.level() == owner.level() && dog.distanceToSqr(owner) <= 4 * 4 && dog.hasLineOfSight(owner)) {
                    e.state = State.ACTIVE;
                    setDirty();
                    return;
                }
                if (now < e.due && dog.level() == owner.level()) return;
            } else if (e.state == State.CALLING && dog.level() == owner.level() && dog.distanceToSqr(owner) <= 16 * 16
                    && !dog.isPassenger() && !dog.mayBeLeashed() && dog.hasLineOfSight(owner) && dog.onGround()) {
                dog.cancelForWhistle();
                dog.perkToyEars();
                FrenchieAwareness.bark(dog, 1.24f);
                dog.getLookControl().setLookAt(owner);
                if (dog.delivery().hasParcel()) tell(owner, "collect", e.name);
                dog.getNavigation().stop();
                e.state = State.APPROACHING;
                e.due = now + 50;
                setDirty();
                return;
            }
            if (e.state == State.DISMISSING && owner != null && dog.level() == owner.level() && dog.distanceToSqr(owner) <= 256) {
                FrenchieAwareness.bark(dog, 1.10f);
            }
            storeLive(dog, e, catchingUp && dog.level() == owner.level());
        } else if (e.saved == null) {
            var pack = owner == null ? null : FrontpackAttachments.packOrNull(owner);
            if (pack != null && pack.hasCarriedFrenchie() && matches(pack.frenchieNBT(), id, e.owner)) {
                e.saved = pack.frenchieNBT();
                FrontpackAttachments.setPack(owner, FrontpackData.DEFAULT);
            } else {
                e.saved = CourierTrips.take(server, e.owner, id);
            }
            if (e.saved == null) {
                // Load only the last known endpoint. Never manufacture a replacement for an unresolved UUID.
                var level = server.getLevel(e.location.dimension());
                if (level != null) {
                    var chunk = ChunkPos.containing(e.location.pos());
                    CourierTrips.holdChunk(level, chunk);
                    if (!CourierTrips.entitiesReady(level, chunk) || now < e.due + 100) return;
                }
                if (owner != null) tell(owner, "unavailable", e.name);
                e.state = State.ACTIVE;
                e.following = false;
                setDirty();
                return;
            }
        }
        if (!catchingUp) e.state = e.state == State.DISMISSING ? State.DISMISSED : State.RETURNING;
        e.following = false;
        e.due = now + 8;
        setDirty();
    }

    private static boolean matches(CompoundTag tag, UUID id, UUID owner) {
        return CompanionNbt.uuid(tag, "UUID").filter(id::equals).isPresent() && ownedTag(tag, owner);
    }

    private void storeLive(FrenchieEntity dog, Entry entry) {
        storeLive(dog, entry, false);
    }

    private void storeLive(FrenchieEntity dog, Entry entry, boolean keepMap) {
        dog.cancelForWhistle(keepMap);
        dog.stopRiding();
        dog.ejectPassengers();
        entry.saved = CompanionNbt.save(dog);
        // The saved leash comes back attached to the owner. Removing its live link must not drop a second lead.
        dog.removeLeash();
        dog.discard();
        setDirty();
    }

    /** An unloaded dog can wake before the server's next roster tick. Honor dismissal before running its old job. */
    public static boolean finishPendingDismissal(FrenchieEntity dog, ServerLevel level) {
        var roster = level.getServer().getDataStorage().get(TYPE);
        if (roster == null) return false;
        var entry = roster.dogs.get(dog.getUUID());
        if (entry == null || entry.state != State.DISMISSING || !ownedBy(dog, entry.owner)) return false;
        roster.storeLive(dog, entry);
        entry.state = State.DISMISSED;
        entry.following = false;
        roster.setDirty();
        return true;
    }

    public static void emergency(FrenchieEntity dog) {
        if (dog.isRemoved() || dog.getOwnerReference() == null || !(dog.level() instanceof ServerLevel level)) return;
        track(dog);
        var roster = get(level);
        var e = roster.dogs.get(dog.getUUID());
        dog.setHealth(dog.getMaxHealth());
        dog.deathTime = 0;
        var bed = dog.petBed();
        roster.storeLive(dog, e);
        // During recovery the entry owns the only copy. Its location is the intended landing.
        if (bed != null) e.location = bed;
        e.state = bed == null ? State.RETURNING : State.RESCUING;
        e.holdingPosition = false;
        e.following = false;
        e.warned = false;
        e.due = 0;
        roster.setDirty();
    }

    private void rescueAtBed(MinecraftServer server, UUID id, Entry e, long now) {
        var level = server.getLevel(e.location.dimension());
        var bed = e.location.pos();
        if (level != null && level.isInWorldBounds(bed) && level.getWorldBorder().isWithinBounds(bed)) {
            var chunk = ChunkPos.containing(bed);
            CourierTrips.holdChunk(level, chunk);
            if (!CourierTrips.entitiesReady(level, chunk)) return;
            if (level.getBlockState(bed).is(FrenchieRegistry.DOG_BED.get())) {
                var landing = CompanionTravel.findLanding(level, bed, null);
                if (landing != null) {
                    if (!CourierTrips.landingReady(level, chunk, landing)) return;
                    var dog = restore(level, id, e, landing, 0);
                    if (dog == null) {
                        e.due = now + 20;
                        return;
                    }
                    if (dog.mayBeLeashed()) dog.dropLeash();
                    dog.settleAtPetBed();
                    var owner = server.getPlayerList().getPlayer(e.owner);
                    if (owner != null) tell(owner, "rescued", e.name);
                    return;
                }
            }
        }
        // Clear the failed assignment so a replacement at the same coordinates can be assigned.
        if (e.saved != null) e.saved.remove("FrenchiePetBed");
        e.state = State.RETURNING;
        setDirty();
    }

    private void arrive(ServerPlayer owner, UUID id, Entry e, long now) {
        if (e.saved == null || !matches(e.saved, id, e.owner)) return;
        Vec3 landing = safeLanding(owner);
        if (landing == null) {
            if (!e.warned) tell(owner, "unsafe", e.name);
            e.warned = true;
            e.due = now + 20;
            return;
        }
        ServerLevel level = owner.level();
        var dog = restore(level, id, e, landing, owner.getYRot());
        if (dog == null) return;
        if (dog.mayBeLeashed()) dog.setLeashedTo(owner, true);
        track(dog);
        dog.perkToyEars();
        dog.getLookControl().setLookAt(owner);
        if (dog.delivery().hasParcel()) tell(owner, "collect", e.name);
    }

    private @Nullable FrenchieEntity restore(ServerLevel level, UUID id, Entry e, Vec3 landing, float yaw) {
        if (e.saved == null || !matches(e.saved, id, e.owner) || CourierTrips.findLoaded(level, id) != null) return null;
        var dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.LOAD);
        if (dog == null) return null;
        CompanionNbt.load(dog, e.saved);
        dog.cancelForWhistle(e.state == State.CATCHING_UP && e.location.dimension().equals(level.dimension()));
        CompanionTravel.land(dog, landing, yaw);
        dog.clearFire();
        dog.setTicksFrozen(0);
        dog.setAirSupply(dog.getMaxAirSupply());
        if (!level.addFreshEntity(dog)) return null;
        e.saved = null;
        e.state = State.ACTIVE;
        e.warned = false;
        setDirty();
        return dog;
    }

    public static @Nullable Vec3 safeLanding(ServerPlayer owner) {
        var level = owner.level();
        Vec3 front = WhistleApproachGoal.front(owner);
        var preferred = CompanionTravel.visibleAt(level, BlockPos.containing(front), owner);
        if (preferred != null) return preferred;
        for (var pos : BlockPos.withinManhattan(owner.blockPosition(), 4, 3, 4)) {
            var landing = CompanionTravel.visibleAt(level, pos, owner);
            if (landing != null) return landing;
        }
        return null;
    }
}
