package net.j40climb.frenchies.common.entity.frenchie.play;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PlaySafety {
    private PlaySafety() {}

    static boolean dangerNearby(FrenchieEntity dog) {
        return dangerNearby(dog, null);
    }

    public static boolean dangerNearby(FrenchieEntity dog, LivingEntity recentlyFallenOwner) {
        return !dog.level().getEntitiesOfClass(LivingEntity.class, dog.getBoundingBox().inflate(8),
                other -> other != dog && other.isAlive() && !other.isSpectator() && dog.distanceToSqr(other) <= 64
                        && isThreatOrFighting(other, recentlyFallenOwner) && dog.hasLineOfSight(other)).isEmpty();
    }

    private static boolean isThreatOrFighting(LivingEntity other, LivingEntity recentlyFallenOwner) {
        if (other.hurtTime > 0 && other != recentlyFallenOwner || other.getLastHurtByMob() != null
                && other.tickCount - other.getLastHurtByMobTimestamp() < 40 || other.getLastHurtMob() != null
                && other.tickCount - other.getLastHurtMobTimestamp() < 40) return true;
        // A tiny vanilla slime can target a player normally throughout the game.
        if (other.getType() == EntityType.SLIME && ((Slime) other).getSize() == 1) return false;
        return other instanceof Enemy || other instanceof Mob mob && mob.getTarget() != null;
    }

    /** Check a short run or hop on level ground, with room for the whole dog along the diagonal. */
    public static boolean clearGroundSegment(Mob mob, Vec3 from, Vec3 to) {
        return clearGroundSegment(mob, from, to, false);
    }

    public static boolean clearGroundSegment(Mob mob, Vec3 from, Vec3 to, boolean retreating) {
        return clearGroundSegment(mob, from, to, retreating, false);
    }

    public static boolean clearBubbleStep(Mob mob, Vec3 from, Vec3 to) {
        return clearGroundSegment(mob, from, to, false, true);
    }

    private static boolean clearGroundSegment(Mob mob, Vec3 from, Vec3 to, boolean retreating, boolean bubbleStep) {
        if (Math.abs(from.y - to.y) > 0.125) return false;
        var level = mob.level();
        double radius = mob.getBbWidth() * 0.5 + 0.025;
        AABB whole = new AABB(from, to).inflate(radius, 0, radius).expandTowards(0, mob.getBbHeight() + 0.65, 0);
        if (!level.getWorldBorder().isWithinBounds(whole)
                || !level.hasChunksAt(BlockPos.containing(whole.minX, whole.minY, whole.minZ),
                        BlockPos.containing(whole.maxX, whole.maxY, whole.maxZ))) return false;
        var others = level.getEntities(mob, whole, e -> !e.isSpectator() && (e instanceof LivingEntity || e.isPushable()));
        var path = new PathfindingContext(level, mob);
        int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to) * 2));
        Vec3 start = from;
        for (int i = 1; i <= steps; i++) {
            Vec3 end = from.lerp(to, (double) i / steps);
            AABB sweep = new AABB(start, end).inflate(radius, 0, radius).expandTowards(0, mob.getBbHeight() + 0.65, 0);
            if (!level.noCollision(mob, sweep) || level.containsAnyLiquid(sweep)) return false;
            for (Entity other : others) {
                if (!other.getBoundingBox().intersects(sweep)) continue;
                // Two hunters can already be touching after a landing. A sweep includes
                // its starting point, so allow a step that separates them without crossing.
                if (bubbleStep && other instanceof FrenchieEntity && separating(other, from, to, radius)) continue;
                return false;
            }
            for (BlockPos feet : BlockPos.betweenClosed(BlockPos.containing(sweep.minX, sweep.minY, sweep.minZ),
                    BlockPos.containing(sweep.maxX, sweep.minY, sweep.maxZ))) {
                BlockPos floor = feet.below();
                var type = WalkNodeEvaluator.getPathTypeStatic(path, feet.mutable());
                if (mob instanceof FrenchieEntity && level.getBlockState(floor).is(Blocks.POWDER_SNOW)
                        //? if >=26.1 {
                        && type == PathType.ON_TOP_OF_POWDER_SNOW) continue;
                        //?} else {
                        /*&& type == PathType.DANGER_POWDER_SNOW) continue;
                        *///?}
                if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                        || mob.getType().isBlockDangerous(level.getBlockState(floor))
                        || type != PathType.WALKABLE && !(retreating && type == PathType.FIRE_IN_NEIGHBOR)) return false;
            }
            start = end;
        }
        return true;
    }

    private static boolean separating(Entity other, Vec3 from, Vec3 to, double radius) {
        var bounds = other.getBoundingBox().inflate(radius, 0, radius);
        double dx = from.x - other.getX(), dz = from.z - other.getZ();
        return from.x > bounds.minX && from.x < bounds.maxX && from.z > bounds.minZ && from.z < bounds.maxZ
                && (to.x <= bounds.minX || to.x >= bounds.maxX || to.z <= bounds.minZ || to.z >= bounds.maxZ)
                && dx * (to.x - from.x) + dz * (to.z - from.z) > 0;
    }
}
