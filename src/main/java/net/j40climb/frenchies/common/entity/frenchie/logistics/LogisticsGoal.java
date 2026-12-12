package net.j40climb.frenchies.common.entity.frenchie.logistics;

import java.util.Comparator;
import java.util.EnumSet;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Local, physical transport. The dog exclusively owns cargo between pickup and accepted insertion. */
public final class LogisticsGoal extends Goal {
    public static final int PICKUP_RADIUS = 5, MAX_DISTANCE = 24;
    private final FrenchieEntity dog;
    private GlobalPos pickup, destination;
    private Direction side = Direction.UP;
    private boolean paused = true;
    private ItemStack cargo = ItemStack.EMPTY;
    private ItemEntity target;
    private long retryAt;

    public LogisticsGoal(FrenchieEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public boolean assigned() { return pickup != null && destination != null; }
    public boolean active() { return assigned() && !paused && LogisticsPlatform.available(); }
    public boolean paused() { return paused; }
    public GlobalPos pickup() { return pickup; }
    public GlobalPos destination() { return destination; }
    public ItemStack cargo() { return cargo; }

    public boolean assign(ServerPlayer player, BlockPos from, BlockPos to, Direction face) {
        if (!dog.isOwnedBy(player) || dog.isPassenger() || dog.isLeashed() || dog.hasCompanionJob()
                || dog.hasToyJob() || !cargo.isEmpty() || !LogisticsPlatform.available()
                || !from.closerThan(to, MAX_DISTANCE + 0.01) || !from.closerToCenterThan(dog.position(), MAX_DISTANCE)
                || !dog.level().hasChunkAt(from) || !dog.level().hasChunkAt(to)) return false;
        if (!(dog.level() instanceof ServerLevel level) || !LogisticsPlatform.destination(level, to, face)) return false;
        pickup = GlobalPos.of(dog.level().dimension(), from.immutable());
        destination = GlobalPos.of(dog.level().dimension(), to.immutable());
        side = face;
        dog.interruptPlay();
        dog.standUp();
        dog.setFrenchieSleeping(false);
        paused = false;
        retryAt = 0;
        sync();
        return true;
    }

    public void pause() {
        paused = true;
        target = null;
        dog.getNavigation().stop();
        sync();
    }

    public boolean resume(ServerPlayer owner) {
        if (!dog.isOwnedBy(owner) || !assigned() || dog.isPassenger() || dog.isLeashed()
                || dog.hasCompanionJob() || dog.hasToyJob() || !LogisticsPlatform.available()
                || pickup.dimension() != dog.level().dimension()
                || !pickup.pos().closerToCenterThan(dog.position(), MAX_DISTANCE)) return false;
        dog.standUp();
        paused = false;
        retryAt = 0;
        sync();
        return true;
    }

    /** Clear only after the owner has room for the complete original stack. */
    public boolean clear(ServerPlayer owner) {
        if (!dog.isOwnedBy(owner)) return false;
        if (!cargo.isEmpty()) {
            int slot = owner.getInventory().getFreeSlot();
            if (slot < 0) return false;
            owner.getInventory().setItem(slot, cargo);
            cargo = ItemStack.EMPTY;
        }
        pause();
        pickup = destination = null;
        sync();
        return true;
    }

    private void sync() { dog.syncLogistics(assigned(), active(), cargo); }

    @Override public boolean canUse() { return active() && !dog.isPassenger() && !dog.isLeashed() && !dog.isOrderedToSit(); }
    @Override public boolean canContinueToUse() { return canUse(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void stop() { target = null; dog.getNavigation().stop(); }

    @Override public void tick() {
        if (!(dog.level() instanceof ServerLevel level)) return;
        if (pickup.dimension() != level.dimension() || destination.dimension() != level.dimension()
                || !pickup.pos().closerToCenterThan(dog.position(), MAX_DISTANCE + PICKUP_RADIUS + 2)) {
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
        if (!cargo.isEmpty()) {
            if (!near(destination.pos())) { approach(destination.pos()); return; }
            dog.getNavigation().stop();
            var hit = level.clip(new net.minecraft.world.level.ClipContext(dog.getEyePosition(),
                    Vec3.atCenterOf(destination.pos()), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, dog));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                    && !hit.getBlockPos().equals(destination.pos())) { approach(destination.pos()); return; }
            int accepted = LogisticsPlatform.insert(level, destination.pos(), side, cargo);
            if (accepted > 0) {
                cargo.shrink(accepted);
                if (cargo.isEmpty()) { cargo = ItemStack.EMPTY; dog.celebrate(); }
                sync();
            }
            // Wait by a blocked/full destination instead of repeatedly crossing the workshop.
            retryAt = now + 40;
            return;
        }
        if (target == null || !eligible(target)) {
            target = level.getEntitiesOfClass(ItemEntity.class, new AABB(pickup.pos()).inflate(PICKUP_RADIUS),
                    this::eligible)
                    .stream().min(Comparator.comparingDouble(dog::distanceToSqr)).orElse(null);
        }
        if (target == null) {
            if (!near(pickup.pos())) approach(pickup.pos());
            else dog.getNavigation().stop();
            retryAt = now + 20;
            return;
        }
        if (dog.distanceToSqr(target) > 2.25 || !dog.hasLineOfSight(target)) {
            dog.getNavigation().moveTo(target, 1.1);
            return;
        }
        ItemStack source = target.getItem();
        cargo = source.split(Math.min(source.getCount(), source.getMaxStackSize()));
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

    private void approach(BlockPos pos) {
        // Inventory blocks are solid; approach a clear neighboring floor instead of pathing inside them.
        BlockPos best = null;
        double distance = Double.MAX_VALUE;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
          for (int step = 0; step <= 1; step++) {
            BlockPos candidate = pos.relative(direction).above(step);
            if (!dog.level().hasChunkAt(candidate) || !dog.level().getBlockState(candidate).isAir()
                    || !dog.level().getBlockState(candidate.above()).isAir()
                    || !dog.level().getBlockState(candidate.below()).isSolid()) continue;
            double d = dog.distanceToSqr(Vec3.atBottomCenterOf(candidate));
            if (d < distance) { best = candidate; distance = d; }
          }
        }
        if (best != null) {
            // The coordinate overload allows a one-block target tolerance. That can end
            // a route outside insertion reach when this target is already beside the chest.
            var path = dog.getNavigation().createPath(best, 0);
            if (path != null) dog.getNavigation().moveTo(path, 1.1);
            else { dog.getNavigation().stop(); retryAt = dog.level().getGameTime() + 40; }
        }
        else { dog.getNavigation().stop(); retryAt = dog.level().getGameTime() + 40; }
    }

    public void save(ValueOutput output) {
        if (pickup != null) output.store("LogisticsPickup", GlobalPos.CODEC, pickup);
        if (destination != null) output.store("LogisticsDestination", GlobalPos.CODEC, destination);
        output.putBoolean("LogisticsPaused", paused);
        output.putInt("LogisticsSide", side.ordinal());
        if (!cargo.isEmpty()) output.store("LogisticsCargo", ItemStack.CODEC, cargo);
    }

    public void load(ValueInput input) {
        pickup = input.read("LogisticsPickup", GlobalPos.CODEC).orElse(null);
        destination = input.read("LogisticsDestination", GlobalPos.CODEC).orElse(null);
        paused = input.getBooleanOr("LogisticsPaused", true);
        int face = input.getIntOr("LogisticsSide", Direction.UP.ordinal());
        side = Direction.values()[Math.clamp(face, 0, Direction.values().length - 1)];
        cargo = input.read("LogisticsCargo", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        if (!LogisticsPlatform.available()) paused = true;
        sync();
    }

    public void dropOnDeath(ServerLevel level) {
        if (cargo.isEmpty()) return;
        //? if >=26.1 {
        dog.spawnAtLocation(level, cargo);
        //?} else {
        /*dog.spawnAtLocation(cargo);
        *///?}
        cargo = ItemStack.EMPTY;
        sync();
    }
}
