package net.j40climb.frenchies.common.entity.frenchie.travel;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Shared footing and placement checks for walking, recall, couriers and unpacking. */
public final class CompanionTravel {
    private CompanionTravel() {}

    public static void land(FrenchieEntity dog, Vec3 position, float yaw) {
        dog.snapTo(position, yaw, 0);
        dog.setDeltaMovement(Vec3.ZERO);
        dog.resetFallDistance();
    }

    public static @Nullable Vec3 visibleAt(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player) {
        Vec3 safe = safeAt(level, pos);
        if (safe == null || player == null) return safe;
        var sight = new ClipContext(safe.add(0, 0.4, 0), player.getEyePosition(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        return level.clip(sight).getType() == HitResult.Type.MISS ? safe : null;
    }

    public static @Nullable Vec3 findLanding(ServerLevel level, BlockPos target, @Nullable ServerPlayer player) {
        for (BlockPos pos : BlockPos.withinManhattan(target, 2, 2, 2)) {
            if (player == null && pos.getX() == target.getX() && pos.getZ() == target.getZ()) continue;
            Vec3 safe = visibleAt(level, pos, player);
            if (safe == null) continue;
            if (player == null && (level.getBlockState(pos).getBlock() instanceof BedBlock
                    || level.getBlockState(pos.below()).getBlock() instanceof BedBlock)) continue;
            return safe;
        }
        return null;
    }

    public static @Nullable Vec3 safeAt(ServerLevel level, BlockPos pos) {
        return safeAt(level, pos, null);
    }

    /** A walking dog may already overlap its own destination. Other occupants still block the spot. */
    public static @Nullable Vec3 safeAt(ServerLevel level, BlockPos pos, @Nullable FrenchieEntity walker) {
        var type = FrenchieRegistry.FRENCHIE.get();
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) return null;
        var floor = pos.below();
        var support = level.getBlockState(floor);
        boolean powder = support.is(Blocks.POWDER_SNOW);
        if ((!powder && (!support.isFaceSturdy(level, floor, Direction.UP) || type.isBlockDangerous(support)))
                || support.is(Blocks.POINTED_DRIPSTONE)
                || !support.getFluidState().isEmpty()) return null;
        if (!level.getFluidState(pos).isEmpty() || type.isBlockDangerous(level.getBlockState(pos))
                || level.getBlockState(pos).is(Blocks.NETHER_PORTAL) || level.getBlockState(pos).is(Blocks.END_PORTAL)
                || level.getBlockState(pos).is(Blocks.END_GATEWAY) || level.getBlockState(pos).is(Blocks.POWDER_SNOW)) return null;
        // DismountHelper samples the floor without a walker, so powder snow has no surface there.
        Vec3 safe = powder ? Vec3.atBottomCenterOf(pos) : DismountHelper.findSafeDismountLocation(type, level, pos, true);
        if (safe == null) return null;
        var bounds = type.getDimensions().makeBoundingBox(safe);
        if (!level.getWorldBorder().isWithinBounds(bounds) || !level.noCollision(walker, bounds) || level.containsAnyLiquid(bounds)
                || !level.getEntities(walker, bounds, other -> !other.isSpectator() && (other instanceof LivingEntity || other.isPickable())).isEmpty()) return null;
        return safe;
    }
}
