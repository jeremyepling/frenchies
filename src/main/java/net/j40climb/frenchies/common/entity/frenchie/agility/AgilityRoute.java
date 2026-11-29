package net.j40climb.frenchies.common.entity.frenchie.agility;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

record AgilityRoute(BlockPos obstacle, AgilityObstacleBlock block, Direction facing, List<Vec3> points) {
    static final double STEP = 0.17;
    private static final double BOUNDARY_EPSILON = 1.0E-5;

    static AgilityRoute at(Level level, BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) return null;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AgilityObstacleBlock obstacle)) return null;
        Direction facing = state.getValue(AgilityObstacleBlock.FACING);
        Vec3 center = Vec3.atBottomCenterOf(pos);
        Vec3 forward = new Vec3(facing.getStepX(), 0, facing.getStepZ());
        Vec3 right = new Vec3(forward.z, 0, -forward.x);
        List<Vec3> waypoints = new ArrayList<>();
        waypoints.add(new Vec3(0, 0, -2));
        switch (obstacle.kind()) {
            case HURDLE -> waypoints.addAll(List.of(
                    new Vec3(0, 0, -1.28), new Vec3(0, 0.54, -0.70), new Vec3(0, 0.68, 0),
                    new Vec3(0, 0.54, 0.70), new Vec3(0, 0, 1.28)));
            case HOOP -> waypoints.addAll(List.of(
                    new Vec3(0, 0, -1.15), new Vec3(0, 0.16, -0.63), new Vec3(0, 0.20, 0),
                    new Vec3(0, 0.16, 0.63), new Vec3(0, 0, 1.15)));
            case WEAVE -> waypoints.addAll(List.of(
                    new Vec3(0.68, 0, -1.3), new Vec3(0.68, 0, 0), new Vec3(-0.68, 0, 0),
                    new Vec3(-0.68, 0, 1.3)));
            case RAMP -> waypoints.addAll(List.of(
                    new Vec3(0, 0, -1.10), new Vec3(0, 0.125, -1.00),
                    new Vec3(0, 0.125, -0.83), new Vec3(0, 0.25, -0.75),
                    new Vec3(0, 0.25, -0.60), new Vec3(0, 0.375, -0.50),
                    new Vec3(0, 0.375, -0.34), new Vec3(0, 0.50, -0.25),
                    new Vec3(0, 0.50, 1.04), new Vec3(0, 0, 1.34)));
            case TUNNEL -> {
                // The tube has a straight, narrow opening at ground level.
            }
        }
        waypoints.add(new Vec3(0, 0, 2));
        List<Vec3> positions = waypoints.stream().map(point ->
                center.add(right.scale(point.x)).add(0, point.y, 0).add(forward.scale(point.z))).toList();
        List<Vec3> samples = new ArrayList<>();
        samples.add(positions.getFirst());
        for (int i = 1; i < positions.size(); i++) {
            Vec3 from = positions.get(i - 1);
            Vec3 to = positions.get(i);
            int steps = (int) Math.ceil(from.distanceTo(to) / STEP);
            for (int step = 1; step <= steps; step++) samples.add(from.lerp(to, (double) step / steps));
        }
        return new AgilityRoute(pos, obstacle, facing, List.copyOf(samples));
    }

    Vec3 entry() {
        return points.getFirst();
    }

    boolean isStillPresent(Level level) {
        if (!level.hasChunkAt(obstacle)) return false;
        var state = level.getBlockState(obstacle);
        return state.is(block) && state.getValue(AgilityObstacleBlock.FACING) == facing;
    }

    boolean hasClearance(FrenchieEntity dog) {
        for (int i = 1; i < points.size(); i++) {
            if (!clearStep(dog, points.get(i - 1), points.get(i), false)) return false;
        }
        return true;
    }

    boolean clearStep(FrenchieEntity dog, Vec3 from, Vec3 to, boolean checkEntities) {
        Vec3 delta = to.subtract(from);
        int grade = obstacle.getY();
        double r = dog.getBbWidth() * 0.5;
        AABB start = new AABB(from.x - r, from.y, from.z - r, from.x + r, from.y + dog.getBbHeight(), from.z + r);
        AABB vertical = start.expandTowards(0, delta.y, 0);
        AABB horizontal = start.move(0, delta.y, 0).expandTowards(delta.x, 0, delta.z);
        AABB bounds = vertical.minmax(horizontal).deflate(BOUNDARY_EPSILON);
        var level = dog.level();
        BlockPos floorMin = BlockPos.containing(bounds.minX, grade - 1, bounds.minZ);
        BlockPos max = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        if (!level.getWorldBorder().isWithinBounds(bounds) || !level.isInWorldBounds(floorMin)
                || !level.isInWorldBounds(max) || !level.hasChunksAt(floorMin, max)
                || !safeTerrain(dog, grade, floorMin, max)
                || !level.noBlockCollision(dog, vertical.deflate(BOUNDARY_EPSILON))
                || !level.noBlockCollision(dog, horizontal.deflate(BOUNDARY_EPSILON))
                || level.containsAnyLiquid(bounds)) return false;
        return !checkEntities || level.getEntities(dog, bounds,
                entity -> !entity.isSpectator() && (entity instanceof LivingEntity || entity.isPushable())).isEmpty();
    }

    private static boolean safeTerrain(FrenchieEntity dog, int grade, BlockPos floorMin, BlockPos max) {
        var level = dog.level();
        for (BlockPos pos : BlockPos.betweenClosed(floorMin, max)) {
            var state = level.getBlockState(pos);
            if (dog.getType().isBlockDangerous(state) || state.is(BlockTags.FIRE)) return false;
            if (pos.getY() == grade - 1 && !state.isFaceSturdy(level, pos, Direction.UP)) return false;
        }
        return true;
    }
}
