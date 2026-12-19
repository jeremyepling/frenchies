package net.j40climb.frenchies.common.entity.frenchie.logistics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;
import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.SavedStack;
import net.j40climb.frenchies.common.entity.frenchie.travel.CompanionTravel;
import net.j40climb.frenchies.internal.toolkit.inventory.StackTransfer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Local, physical transport. The dog exclusively owns cargo between pickup and accepted insertion. */
public final class LogisticsGoal extends Goal {
    public static final int PICKUP_RADIUS = 5, MAX_DISTANCE = 24;
    private final FrenchieEntity dog;
    private GlobalPos pickup, destination;
    private Direction side = Direction.UP;
    private boolean paused = true;
    // A wrench link is valid only for this live assignment, never for a replacement or a reload.
    private UUID clearToken;

    private final SavedStack cargo = new SavedStack("LogisticsCargo");
    private final PickupAttempts attempts = new PickupAttempts();
    private ItemEntity target;
    private long retryAt;

    public LogisticsGoal(FrenchieEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean hasRoute() { return pickup != null && destination != null; }
    public boolean assigned() { return cargo.occupied() || hasRoute(); }
    public boolean active() { return hasRoute() && !paused && LogisticsPlatform.available(); }
    public boolean paused() { return paused; }
    public GlobalPos pickup() { return pickup; }
    public GlobalPos destination() { return destination; }
    public ItemStack cargo() { return cargo.get(); }
    public boolean hasUnresolvedCargo() { return cargo.unresolved(); }

    public UUID clearToken() {
        if (clearToken == null) clearToken = UUID.randomUUID();
        return clearToken;
    }

    public boolean acceptsClear(UUID token) {
        return assigned() && token.equals(clearToken);
    }

    public boolean assign(ServerPlayer player, BlockPos from, BlockPos to, Direction face) {
        if (!dog.isOwnedBy(player) || !CompanionOrders.of(dog).free() || dog.isLeashed()
                || cargo.occupied() || !LogisticsPlatform.available()
                || !from.closerThan(to, MAX_DISTANCE + 0.01) || !from.closerToCenterThan(dog.position(), MAX_DISTANCE)
                || !dog.level().hasChunkAt(from) || !dog.level().hasChunkAt(to)) return false;
        if (!(dog.level() instanceof ServerLevel level) || !LogisticsPlatform.destination(level, to, face)) return false;
        pickup = GlobalPos.of(dog.level().dimension(), from.immutable());
        destination = GlobalPos.of(dog.level().dimension(), to.immutable());
        side = face;
        clearToken = null;
        startRoute();
        return true;
    }

    public void pause() {
        if (paused) return;
        paused = true;
        target = null;
        dog.getNavigation().stop();
        sync();
    }

    private boolean withinRoute() {
        return pickup.dimension() == dog.level().dimension() && destination.dimension() == dog.level().dimension()
                && pickup.pos().closerToCenterThan(dog.position(), MAX_DISTANCE + PICKUP_RADIUS + 2);
    }

    public boolean canResume(ServerPlayer owner) {
        return dog.isOwnedBy(owner) && hasRoute() && paused && !dog.isLeashed()
                && CompanionOrders.of(dog).free() && !cargo.unresolved() && LogisticsPlatform.available()
                && withinRoute();
    }

    public boolean resume(ServerPlayer owner) {
        if (!canResume(owner)) return false;
        startRoute();
        return true;
    }

    private void startRoute() {
        dog.beginOwnerOrder();
        paused = false;
        retryAt = 0;
        sync();
    }

    /** Clear only after the owner has room for the complete original stack. */
    public boolean clear(ServerPlayer owner) {
        if (!dog.isOwnedBy(owner) || cargo.unresolved()) return false;
        if (!cargo().isEmpty()) {
            int slot = owner.getInventory().getFreeSlot();
            if (slot < 0) return false;
            owner.getInventory().setItem(slot, cargo());
            cargo.set(ItemStack.EMPTY);
        }
        pause();
        clearToken = null;
        pickup = destination = null;
        sync();
        return true;
    }

    private void sync() { dog.syncLogistics(assigned(), active(), cargo()); }

    @Override public boolean canUse() { return active() && !dog.isPassenger() && !dog.isLeashed() && !dog.isOrderedToSit(); }
    @Override public boolean canContinueToUse() { return canUse(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void stop() { target = null; dog.getNavigation().stop(); }

    @Override public void tick() {
        if (!canUse() || !(dog.level() instanceof ServerLevel level)) return;
        if (!withinRoute()) {
            pause();
            return;
        }
        long now = level.getGameTime();
        if (now < retryAt) return;
        retryAt = now + 10;
        // Never resolve blocks, capabilities or navigation into unloaded chunks.
        if (!level.hasChunkAt(pickup.pos()) || !level.hasChunkAt(destination.pos())) {
            dog.getNavigation().stop();
            retryAt = now + 40;
            return;
        }
        if (!cargo().isEmpty()) {
            if (!near(destination.pos()) || !canSeeDestination(dog.getEyePosition())) {
                approach(level, destination.pos(), true);
                return;
            }
            dog.getNavigation().stop();
            ItemStack carried = cargo();
            int accepted = StackTransfer.move(carried.getCount(),
                    () -> LogisticsPlatform.insert(level, destination.pos(), side, carried), carried::shrink);
            if (accepted > 0) {
                if (cargo().isEmpty()) { cargo.set(ItemStack.EMPTY); dog.celebrate(); }
                sync();
            }
            // Wait by a blocked/full destination instead of repeatedly crossing the workshop.
            retryAt = now + 40;
            return;
        }
        if (target == null || !eligible(target)) {
            attempts.startSearch(now);
            target = level.getEntitiesOfClass(ItemEntity.class, new AABB(pickup.pos()).inflate(PICKUP_RADIUS),
                    item -> attempts.available(item.getUUID()) && eligible(item))
                    .stream().min(Comparator.comparingDouble(dog::distanceToSqr)).orElse(null);
        }
        if (target == null) {
            if (!near(pickup.pos())) approach(level, pickup.pos(), false);
            else dog.getNavigation().stop();
            retryAt = now + 20;
            return;
        }
        if (dog.distanceToSqr(target) > 2.25 || !dog.hasLineOfSight(target)) {
            if (attempts.keepTrying(target.getUUID(), dog.distanceTo(target), now)) {
                dog.getNavigation().moveTo(target, 1.1);
            } else {
                target = null;
                dog.getNavigation().stop();
            }
            return;
        }
        ItemStack source = target.getItem();
        cargo.set(source.split(Math.min(source.getCount(), source.getMaxStackSize())));
        if (source.isEmpty()) target.discard(); else target.setItem(source);
        target = null;
        sync();
    }

    private boolean eligible(ItemEntity item) {
        var recipient = ((net.j40climb.frenchies.mixin.LooseItemAccess) (Object) item).frenchies$pickupTarget();
        return item.isAlive() && !item.hasPickUpDelay() && !item.getItem().isEmpty()
                && (recipient == null || dog.getOwnerReference() != null
                    && recipient.equals(dog.getOwnerReference().getUUID()))
                && dog.level().hasChunkAt(item.blockPosition())
                && pickup.pos().closerToCenterThan(item.position(), PICKUP_RADIUS + 0.5);
    }

    private boolean near(BlockPos pos) {
        return pos.closerToCenterThan(dog.position(), 2.25)
                && Math.abs(dog.getY() - pos.getY()) <= 1.5;
    }

    private boolean canSeeDestination(Vec3 eyes) {
        var hit = dog.level().clip(new ClipContext(eyes, Vec3.atCenterOf(destination.pos()),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dog));
        return hit.getType() != HitResult.Type.BLOCK || hit.getBlockPos().equals(destination.pos());
    }

    private void approach(ServerLevel level, BlockPos pos, boolean inserting) {
        // Include corners so an owner, another dog or a wall beside the chest needn't block delivery.
        var stands = new ArrayList<BlockPos>(16);
        for (BlockPos candidate : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) {
            if (candidate.getX() != pos.getX() || candidate.getZ() != pos.getZ()) stands.add(candidate.immutable());
        }
        stands.sort(Comparator.comparingDouble(stand -> dog.distanceToSqr(Vec3.atBottomCenterOf(stand))));
        for (var stand : stands) {
            Vec3 feet = CompanionTravel.safeAt(level, stand, dog);
            if (feet == null || inserting && !canSeeDestination(feet.add(0, dog.getEyeHeight(), 0))) continue;
            // Exact reach matters here. The far side of a full-length route exceeds vanilla follow range.
            var path = dog.getNavigation().createPath(stand, 0, MAX_DISTANCE + PICKUP_RADIUS + 8);
            if (path != null && path.canReach() && dog.getNavigation().moveTo(path, 1.1)) return;
        }
        dog.getNavigation().stop();
        retryAt = dog.level().getGameTime() + 40;
    }

    public void save(ValueOutput output) {
        if (pickup != null) output.store("LogisticsPickup", GlobalPos.CODEC, pickup);
        if (destination != null) output.store("LogisticsDestination", GlobalPos.CODEC, destination);
        output.putBoolean("LogisticsPaused", paused);
        output.putInt("LogisticsSide", side.ordinal());
        cargo.save(output);
    }

    public void load(ValueInput input) {
        clearToken = null;
        pickup = input.read("LogisticsPickup", GlobalPos.CODEC).orElse(null);
        destination = input.read("LogisticsDestination", GlobalPos.CODEC).orElse(null);
        paused = input.getBooleanOr("LogisticsPaused", true);
        int face = input.getIntOr("LogisticsSide", Direction.UP.ordinal());
        side = Direction.values()[Math.clamp(face, 0, Direction.values().length - 1)];
        cargo.load(input, dog.registryAccess());
        target = null;
        retryAt = 0;
        if (!hasRoute() || cargo.unresolved() || !LogisticsPlatform.available()) paused = true;
        sync();
    }

    public void dropOnDeath(ServerLevel level) {
        cargo.preserveOnDeath(level, dog);
        if (cargo().isEmpty()) return;
        //? if >=26.1 {
        dog.spawnAtLocation(level, cargo());
        //?} else {
        /*dog.spawnAtLocation(cargo());
        *///?}
        cargo.set(ItemStack.EMPTY);
        sync();
    }
}
