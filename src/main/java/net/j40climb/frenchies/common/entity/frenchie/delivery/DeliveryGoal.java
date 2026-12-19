package net.j40climb.frenchies.common.entity.frenchie.delivery;

import net.j40climb.frenchies.common.block.MailboxDirectory;
import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.SavedStack;
import net.j40climb.frenchies.common.entity.frenchie.reaction.FrenchieAwareness;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

/** Handles the visible farewell and the handoff. CourierTrips owns dogs between those two events. */
public final class DeliveryGoal extends Goal {
    private static final int WALK_OFF = 20;
    private static final int MAX_DEPARTURE_TICKS = 80;
    private static final int REMINDER_TICKS = 20 * 30;
    private final FrenchieEntity dog;
    private @Nullable DeliveryDialog dialog;
    private @Nullable GlobalPos fixedDestination;
    private @Nullable MailboxDirectory.Address mailbox;
    private @Nullable UUID recipient;
    private final SavedStack parcel = new SavedStack("FrenchieParcel");
    private DeliveryPhase phase = DeliveryPhase.IDLE;
    private boolean announced;
    private long nextReminder;
    private @Nullable BlockPos departure;
    private int departureTicks;
    private int plannedSeconds;
    private int reactionTicks;

    public int handoffPhase() {
        return waitingRecipient() != null ? 1 : phase.reaction();
    }

    private void reaction(DeliveryPhase stage, int ticks) {
        phase = stage;
        reactionTicks = ticks;
        dog.getNavigation().stop();
        dog.setPose(stage == DeliveryPhase.LOOKING_UP ? Pose.SITTING : Pose.STANDING);
        dog.resetLastPoseChangeTick(dog.level().getGameTime());
        dog.syncCompanionJob();
    }

    public DeliveryGoal(FrenchieEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public void openDialog(ServerPlayer owner, InteractionHand hand) {
        dialog = new DeliveryDialog(dog, owner, hand);
    }

    public void closeDialog() {
        dialog = null;
    }

    public boolean isDialogOpen() {
        return dialog != null && dialog.isOpen();
    }

    @Nullable DeliveryDialog dialog() {
        return dialog;
    }

    public boolean goingHome() {
        return phase.homeOrder();
    }

    public boolean hasParcel() {
        return parcel.occupied();
    }

    public boolean hasUnresolvedParcel() {
        return parcel.unresolved();
    }

    public @Nullable UUID waitingRecipient() {
        return phase == DeliveryPhase.AT_HANDOFF && hasParcel() ? recipient : null;
    }

    static boolean isBedHead(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD;
    }

    static int travelSeconds(ServerLevel from, Vec3 start, ServerLevel to, Vec3 end) {
        if (from != to) {
            double fromScale = from.dimensionType().coordinateScale();
            double toScale = to.dimensionType().coordinateScale();
            start = start.multiply(fromScale, 1, fromScale);
            end = end.multiply(toScale, 1, toScale);
        }
        return (int) (3 + Math.ceil(start.distanceTo(end) / 16));
    }

    boolean start(ServerPlayer owner, InteractionHand hand, @Nullable ServerPlayer target,
                  @Nullable GlobalPos endpoint, @Nullable MailboxDirectory.Address address) {
        if (!CompanionOrders.of(dog).free() || hasParcel() || owner.getItemInHand(hand).isEmpty()) return false;
        beginOrder(owner, owner.getItemInHand(hand).split(1), target, endpoint, address);
        return true;
    }

    public boolean startHome(ServerPlayer owner, GlobalPos bed) {
        if (!dog.isAlive() || !dog.isOwnedBy(owner) || hasParcel() || !CompanionOrders.of(dog).free()) return false;
        var level = owner.level().getServer().getLevel(bed.dimension());
        if (level == null || (level.hasChunkAt(bed.pos()) && !isBedHead(level, bed.pos()))) return false;
        beginOrder(owner, ItemStack.EMPTY, null, bed, null);
        return true;
    }

    private void beginOrder(ServerPlayer owner, ItemStack bundle, @Nullable ServerPlayer target,
                            @Nullable GlobalPos endpoint, @Nullable MailboxDirectory.Address address) {
        parcel.set(bundle);
        dog.syncParcel(bundle);
        phase = bundle.isEmpty() ? DeliveryPhase.GOING_HOME : DeliveryPhase.OUTBOUND;
        fixedDestination = endpoint;
        mailbox = address;
        recipient = target == null ? null : target.getUUID();
        announced = false;
        nextReminder = 0;
        var level = (ServerLevel) dog.level();
        var destination = target != null ? target.level() : level.getServer().getLevel(endpoint.dimension());
        //? if <26.3 {
        var end = target != null ? target.position() : endpoint.pos().getBottomCenter();
        //?} else {
        /*var end = target != null ? target.position() : Vec3.atBottomCenterOf(endpoint.pos());
        *///?}
        plannedSeconds = CourierTrips.plannedSeconds(level, dog.position(), destination, end);
        beginDeparture(level);
        dog.beginOwnerOrder();
        dog.syncCompanionJob();
        CourierTrips.track(dog);
        if (goingHome()) tell(owner, "home_started", dog.getName());
        else if (mailbox != null) tell(owner, "started", label("mailbox", mailbox.name()));
        else tell(owner, "started", target == null ? label("home") : target.getName());
    }

    private void beginDeparture(ServerLevel level) {
        departure = dog.blockPosition();
        departureTicks = 0;
        // Only the brief send-off needs the dog to tick if the sender immediately leaves.
        CourierTrips.holdChunk(level, dog.chunkPosition());
    }

    public boolean collect(ServerPlayer owner, InteractionHand emptyHand) {
        if (!dog.isOwnedBy(owner) || !owner.getItemInHand(emptyHand).isEmpty()
                || (!canUse() && !hasParcel()) || hasUnresolvedParcel()) return false;
        boolean retained = phase == DeliveryPhase.RETAINED;
        boolean atBed = phase == DeliveryPhase.AT_HANDOFF && recipient == null;
        String message = hasParcel() ? (atBed ? "collected" : "returned") : "home_stopped";
        if (hasParcel()) {
            owner.setItemInHand(emptyHand, parcel.get());
            clearParcel();
        }
        cancelForCompanion();
        if (!retained) {
            dog.getNavigation().stop();
            dog.sitDown();
            tell(owner, message);
        }
        dog.syncCompanionJob();
        return true;
    }

    private void clearParcel() {
        parcel.set(ItemStack.EMPTY);
        dog.syncParcel(ItemStack.EMPTY);
    }

    /** Whistle cancellation leaves uncollected cargo in its original slot, without an address. */
    public void cancelForCompanion() {
        phase = DeliveryPhase.cancelled(hasParcel());
        fixedDestination = null;
        mailbox = null;
        recipient = null;
        departure = null;
        reactionTicks = 0;
        CourierTrips.forget(dog);
    }

    public boolean recall(ServerPlayer owner) {
        if (!canUse() || !dog.isAlive() || !dog.isOwnedBy(owner)) return false;
        if (phase == DeliveryPhase.AWAITING_COLLECTION && dog.level() == owner.level() && owner.isWithinEntityInteractionRange(dog, 0)) {
            tell(owner, "recover");
            return true;
        }
        phase = phase.beginReturn();
        CourierTrips.depart(dog, null, null, true, 0);
        return true;
    }

    public void dropOnDeath(ServerLevel level) {
        // A retained parcel can still have a stop from before its provider disappeared.
        CourierTrips.forget(dog);
        if (parcel.unresolved()) {
            parcel.preserveOnDeath(level, dog);
            phase = DeliveryPhase.IDLE;
            return;
        }
        if (parcel.get().isEmpty()) return;
        ItemStack parcel = this.parcel.get();
        dog.spawnAtLocation(level, parcel);
        clearParcel();
        phase = DeliveryPhase.IDLE;
    }

    @Override
    public boolean canUse() {
        return phase.active();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!canUse()) return;
        CourierTrips.track(dog);
        ServerLevel level = (ServerLevel) dog.level();
        var server = level.getServer();
        var ownerId = dog.getOwnerReference();
        if (ownerId == null) return;
        var owner = server.getPlayerList().getPlayer(ownerId.getUUID());
        var player = recipient == null ? null : server.getPlayerList().getPlayer(recipient);
        if (phase.reaction() != 0) {
            if (!available(player) || player.level() != level || dog.distanceToSqr(player) > 36) {
                sendBack(owner, null);
            } else if (phase == DeliveryPhase.LOOKING_UP) {
                dog.getLookControl().setLookAt(player, 35, 30);
                if (--reactionTicks <= 0) {
                    reaction(DeliveryPhase.GLANCING, 12);
                    dog.setYRot(dog.getYRot() + 80F);
                    dog.yBodyRot = dog.getYRot();
                }
            } else {
                dog.getLookControl().setLookAt(player, 35, 30);
                if (--reactionTicks <= 0) sendBack(owner, null);
            }
            return;
        }
        if (phase.returning()) {
            sendBack(owner, null);
            return;
        }
        if (phase != DeliveryPhase.AWAITING_COLLECTION && recipient != null && !available(player)) {
            sendBack(owner, "unavailable");
            return;
        }
        if (phase.waiting()) {
            if (!announced || dog.tickCount % 10 == 0) handOff(level, owner, player);
            return;
        }
        ServerLevel destinationLevel = player != null ? (ServerLevel) player.level() : fixedDestination == null ? null : server.getLevel(fixedDestination.dimension());
        if (destinationLevel == null) {
            sendBack(owner, missingDestinationMessage());
            return;
        }
        //? if <26.3 {
        if (departure == null || dog.position().distanceToSqr(departure.getBottomCenter()) > 24 * 24) {
        //?} else {
        /*if (departure == null || dog.position().distanceToSqr(Vec3.atBottomCenterOf(departure)) > 24 * 24) {
        *///?}
            beginDeparture(level); // Legacy order or the courier was carried elsewhere.
        }
        //? if <26.3 {
        Vec3 end = player != null ? player.position() : fixedDestination.pos().getBottomCenter();
        Vec3 start = departure.getBottomCenter();
        //?} else {
        /*Vec3 end = player != null ? player.position() : Vec3.atBottomCenterOf(fixedDestination.pos());
        Vec3 start = Vec3.atBottomCenterOf(departure);
        *///?}
        double scale = DimensionType.getTeleportationScale(destinationLevel.dimensionType(), level.dimensionType());
        Vec3 direction = new Vec3(end.x * scale - start.x, 0, end.z * scale - start.z);
        if (direction.lengthSqr() < 1) direction = dog.getForward().multiply(1, 0, 1);
        double walk = Math.min(WALK_OFF, Math.max(2, direction.length()));
        if (++departureTicks >= MAX_DEPARTURE_TICKS || (departureTicks >= 10 && dog.position().distanceTo(start) >= walk - 0.5)) {
            long remainingTicks = plannedSeconds > 0 ? Math.max(0, 20L * plannedSeconds - departureTicks)
                    : 20L * travelSeconds(level, start, destinationLevel, end);
            CourierTrips.departAfterTicks(dog, recipient, fixedDestination, false, remainingTicks);
            return;
        }
        if (departureTicks == 1 || departureTicks % 20 == 0) {
            Vec3 waypoint = start.add(direction.normalize().scale(walk));
            dog.getNavigation().moveTo(dog.getNavigation().createPath(BlockPos.containing(waypoint), 1), 1.2);
        }
    }

    public static boolean available(@Nullable ServerPlayer p) {
        return p != null && p.isAlive() && !p.isSpectator();
    }

    void arrived(boolean back) {
        boolean celebrate = back && phase.delivered();
        phase = phase.arrived(back);
        announced = false;
        departure = null;
        if (phase == DeliveryPhase.AT_HOME) {
            dog.sitDown();
        } else if (waitingRecipient() != null) {
            dog.setPose(Pose.SITTING);
            dog.resetLastPoseChangeTick(dog.level().getGameTime());
        } else if (back && !canUse()) {
            dog.standUp();
            if (celebrate) dog.celebrate();
        }
        dog.syncCompanionJob();
    }

    private String missingDestinationMessage() {
        if (mailbox != null) return "mailbox_unavailable";
        return goingHome() ? "home_missing" : "bed_missing";
    }

    private void handOff(ServerLevel level, @Nullable ServerPlayer owner, @Nullable ServerPlayer player) {
        if (phase == DeliveryPhase.AWAITING_COLLECTION) {
            if (!announced) tell(owner, "recover");
        } else if (recipient == null) {
            var endpointLevel = fixedDestination == null ? null : level.getServer().getLevel(fixedDestination.dimension());
            if (endpointLevel == null) {
                sendBack(owner, missingDestinationMessage());
                return;
            }
            //? if <26.3 {
            if (endpointLevel != level || dog.position().distanceToSqr(fixedDestination.pos().getBottomCenter()) > 16) {
            //?} else {
            /*if (endpointLevel != level || dog.position().distanceToSqr(Vec3.atBottomCenterOf(fixedDestination.pos())) > 16) {
            *///?}
                // A waiting courier can be picked up and released somewhere else.
                //? if <26.3 {
                CourierTrips.depart(dog, null, fixedDestination, false, travelSeconds(level, dog.position(), endpointLevel, fixedDestination.pos().getBottomCenter()));
                //?} else {
                /*CourierTrips.depart(dog, null, fixedDestination, false, travelSeconds(level, dog.position(), endpointLevel, Vec3.atBottomCenterOf(fixedDestination.pos())));
                *///?}
                return;
            }
            if (mailbox != null) {
                var box = MailboxDirectory.get(level.getServer()).resolve(level.getServer(), mailbox);
                if (box.isPresent() && hasParcel() && box.get().deposit(parcel.get())) {
                    clearParcel();
                    phase = DeliveryPhase.COMPLETED;
                    sendBack(owner, "mailbox_delivered");
                } else {
                    sendBack(owner, "mailbox_unavailable");
                }
                return;
            }
            if (!isBedHead(level, fixedDestination.pos())) {
                sendBack(owner, missingDestinationMessage());
                return;
            }
            if (!announced) tell(owner, goingHome() ? "home_waiting" : "at_bed");
        } else if (player != null) {
            if (player.level() != level || dog.distanceToSqr(player) > 36 || !dog.hasLineOfSight(player)) {
                // They moved while making room. Use another timed hop to their current location.
                CourierTrips.depart(dog, recipient, fixedDestination, false,
                        travelSeconds(level, dog.position(), player.level(), player.position()));
                return;
            }
            dog.getLookControl().setLookAt(player, 30, 30);
            if (level.getGameTime() >= nextReminder) announce(player);
            // A disconnect or teleport must still wake the courier on its next handoff check.
            CourierTrips.holdChunk(level, dog.chunkPosition());
        }
        announced = true;
    }

    private void announce(ServerPlayer recipient) {
        FrenchieAwareness.bark(dog, 0.95F);
        tell(recipient, "accept", dog.getName());
        nextReminder = dog.level().getGameTime() + REMINDER_TICKS;
    }

    public void accept(ServerPlayer player) {
        if (!player.getUUID().equals(waitingRecipient()) || !available(player)
                || dog.level() != player.level() || !player.isWithinEntityInteractionRange(dog, 0)) return;
        if (dog.level().getGameTime() >= nextReminder) announce(player);
        int slot = player.getInventory().getFreeSlot();
        if (slot < 0) {
            tell(player, "need_slot", dog.getName());
            return;
        }
        player.getInventory().setItem(slot, parcel.get());
        clearParcel();
        tell(player, "received", dog.getName());
        var owner = player.level().getServer().getPlayerList().getPlayer(dog.getOwnerReference().getUUID());
        tell(owner, "complete", player.getName());
        reaction(DeliveryPhase.LOOKING_UP, 60);
    }

    private void sendBack(@Nullable ServerPlayer owner, @Nullable String message) {
        phase = phase.beginReturn();
        dog.standUp();
        if (message != null) tell(owner, message);
        var level = (ServerLevel) dog.level();
        int seconds = owner == null ? 3 : travelSeconds(level, dog.position(), owner.level(), owner.position());
        CourierTrips.depart(dog, null, null, true, seconds);
    }

    public void save(ValueOutput output) {
        parcel.save(output);
        phase.save(output);
        if (!canUse()) return;
        if (phase.reaction() != 0) output.putInt("FrenchieHandoffTicks", reactionTicks);
        if (mailbox != null) output.store("FrenchieMailbox", MailboxDirectory.Address.CODEC, mailbox);
        else if (fixedDestination != null) output.store("FrenchieHomeBed", GlobalPos.CODEC, fixedDestination);
        if (recipient != null) output.store("FrenchieRecipient", UUIDUtil.CODEC, recipient);
        if (departure != null) output.store("FrenchieDeparture", BlockPos.CODEC, departure);
        output.putInt("FrenchieDepartureTicks", departureTicks);
        output.putInt("FrenchiePlannedSeconds", plannedSeconds);
        output.putLong("FrenchieNextParcelReminder", nextReminder);
    }

    public void load(ValueInput input) {
        mailbox = input.read("FrenchieMailbox", MailboxDirectory.Address.CODEC).orElse(null);
        fixedDestination = mailbox != null ? mailbox.location() : input.read("FrenchieHomeBed", GlobalPos.CODEC).orElse(null);
        parcel.load(input, dog.registryAccess());
        dog.syncParcel(parcel.get());
        phase = parcel.unresolved() ? DeliveryPhase.RETAINED : DeliveryPhase.load(input, hasParcel());
        announced = false;
        reactionTicks = Math.clamp(input.getIntOr("FrenchieHandoffTicks", 0), 0, 60);
        recipient = input.read("FrenchieRecipient", UUIDUtil.CODEC).orElse(null);
        departure = input.read("FrenchieDeparture", BlockPos.CODEC).orElse(null);
        departureTicks = input.getIntOr("FrenchieDepartureTicks", 0);
        plannedSeconds = input.getIntOr("FrenchiePlannedSeconds", 0);
        nextReminder = input.getLongOr("FrenchieNextParcelReminder", 0);
    }

    static Component label(String key, Object... args) {
        return Component.translatable("frenchie.frenchies.delivery." + key, args);
    }

    public static void tell(@Nullable ServerPlayer player, String key, Object... args) {
        if (player != null) CompanionMessages.overlay(player, label(key, args));
    }
}
