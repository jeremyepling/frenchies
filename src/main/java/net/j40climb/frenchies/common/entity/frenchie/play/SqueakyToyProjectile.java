package net.j40climb.frenchies.common.entity.frenchie.play;

import net.j40climb.frenchies.common.item.SqueakyToyItem;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
//? if >=26.1 {
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
//?} else {
/*import java.util.UUID;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
*///?}
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Carries the actual toy until it can become a normal pickup. */
public final class SqueakyToyProjectile extends ThrowableItemProjectile {
    private static final double MAX_RANGE_SQUARED = 20 * 20;

    private Vec3 launchPosition;
    private boolean waitingToDrop;
    //? if <26.1 {
    /*private UUID throwerId;
    *///?}

    public SqueakyToyProjectile(EntityType<? extends SqueakyToyProjectile> type, Level level) {
        super(type, level);
        launchPosition = position();
    }

    public SqueakyToyProjectile(ServerLevel level, Player player, ItemStack stack, Vec3 velocity) {
        //? if >=26.1 {
        super(FrenchieRegistry.THROWN_SQUEAKY_TOY.get(), player.getX(), player.getEyeY() - 0.22, player.getZ(), level, stack);
        //?} else {
        /*super(FrenchieRegistry.THROWN_SQUEAKY_TOY.get(), player.getX(), player.getEyeY() - 0.22, player.getZ(), level);
        setItem(stack.copy());
        throwerId = player.getUUID();
        *///?}
        setOwner(player);
        launchPosition = position();
        setDeltaMovement(velocity);
    }

    @Override
    protected Item getDefaultItem() {
        return FrenchieRegistry.SQUEAKY_TOY.get();
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel level && (waitingToDrop || mustEndFlight(level))) {
            dropToy(level);
            return;
        }
        super.tick();
        if (!isRemoved() && level() instanceof ServerLevel level && isInWater()) dropToy(level);
    }

    private boolean mustEndFlight(ServerLevel level) {
        Vec3 velocity = getDeltaMovement();
        // The vanilla step applies air drag, so its horizontal movement is at most this long.
        if (outsideRange(position().add(velocity))) return true;
        var swept = getBoundingBox().expandTowards(velocity);
        return !level.hasChunksAt(Mth.floor(swept.minX), Mth.floor(swept.minZ),
                Mth.floor(swept.maxX), Mth.floor(swept.maxZ));
    }

    private boolean outsideRange(Vec3 at) {
        return at.subtract(launchPosition).horizontalDistanceSqr() > MAX_RANGE_SQUARED;
    }

    @Override
    protected ProjectileDeflection hitTargetOrDeflectSelf(HitResult hit) {
        // A loader may veto an impact and let the projectile advance to the end of its step.
        //? if >=26.1 {
        if (position().distanceToSqr(hit.getLocation()) > 1.0E-7) return ProjectileDeflection.NONE;
        //?} else {
        /*setPos(hit.getLocation());
        *///?}
        if (level() instanceof ServerLevel level) {
            if (hit instanceof BlockHitResult blockHit && !blockHit.isInside()) {
                // Make room for the pickup on the exposed side of the contacted face.
                var face = blockHit.getDirection();
                double verticalOffset = face.getStepY() > 0 ? 0.01 : face.getStepY() * 0.26;
                Vec3 pickupPosition = position().add(face.getStepX() * 0.13, verticalOffset, face.getStepZ() * 0.13);
                if (!outsideRange(pickupPosition)) setPos(pickupPosition);
            }
            dropToy(level);
        }
        return ProjectileDeflection.NONE;
    }

    private void dropToy(ServerLevel level) {
        ItemEntity toy = new ItemEntity(level, getX(), getY(), getZ(), getItem().copy(), 0, 0, 0);
        toy.setPickUpDelay(20);
        //? if >=26.1 {
        toy.setTarget(owner == null ? null : owner.getUUID());
        //?} else {
        /*toy.setTarget(throwerId);
        *///?}
        toy.setUnlimitedLifetime();
        if (!level.addFreshEntity(toy)) {
            // Retain custody if another mod rejects this item spawn and retry from the same spot.
            waitingToDrop = true;
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        discard();
        if (getOwner() instanceof Player player && player.level() == level && player.isAlive() && !player.isSpectator()) {
            SqueakyToyItem.offerFetch(level, player, toy);
        }
    }

    @Override
    //? if >=26.1 {
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
    //?} else {
    /*protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        var output = new ValueOutput(tag, registryAccess());
    *///?}
        output.store("LaunchPosition", Vec3.CODEC, launchPosition);
        output.putBoolean("WaitingToDrop", waitingToDrop);
    }

    @Override
    //? if >=26.1 {
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
    //?} else {
    /*protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        throwerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        var input = new ValueInput(tag, registryAccess());
    *///?}
        launchPosition = input.read("LaunchPosition", Vec3.CODEC).orElseGet(this::position);
        waitingToDrop = input.getBooleanOr("WaitingToDrop", false);
    }
}
