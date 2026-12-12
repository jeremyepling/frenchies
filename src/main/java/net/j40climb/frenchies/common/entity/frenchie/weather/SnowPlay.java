package net.j40climb.frenchies.common.entity.frenchie.weather;

import static net.j40climb.frenchies.common.entity.frenchie.play.PlayStages.Weather.*;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A short, cosmetic dive over the snow surface, driven by the goal that owns movement. */
public final class SnowPlay {
    private final FrenchieEntity dog;
    private @Nullable Vec3 approach;
    private @Nullable Vec3 plowEnd;
    private int ticks;

    public SnowPlay(FrenchieEntity dog) {
        this.dog = dog;
    }

    public boolean active() { return approach != null; }

    public boolean stillAtToy(Vec3 toy) {
        return approach != null && BlockPos.containing(approach).equals(BlockPos.containing(toy));
    }

    void start(Vec3 target) {
        approach = target;
        dog.getNavigation().stop();
        stage(SNOW_APPROACH);
    }

    /** Plow across the toy's own landing cell even when this is a single square of snow. */
    public boolean startAtToy(Vec3 toy) {
        if (!dog.onGround() || !isSnow(toy)) return false;
        BlockPos cell = BlockPos.containing(toy);
        Vec3 center = new Vec3(cell.getX() + 0.5, toy.y, cell.getZ() + 0.5);
        Vec3 direction = center.subtract(dog.position()).multiply(1, 0, 1);
        if (direction.lengthSqr() < 0.01) direction = Vec3.directionFromRotation(0, dog.getYRot());
        Vec3 offset = direction.normalize().scale(0.42);
        Vec3 entry = center.subtract(offset);
        Vec3 exit = center.add(offset);
        if (!safeSegment(dog.position(), entry) || !safeSegment(entry, exit)) return false;
        plowEnd = exit;
        start(entry);
        return true;
    }

    public void tick() {
        if (approach == null) return;
        if (!dog.onGround() || dog.isInWater() || !isSnow(approach)) {
            stop();
            return;
        }
        ++ticks;
        switch (dog.weatherStage()) {
            case SNOW_APPROACH -> {
                if (ticks >= 38 || !safeSegment(dog.position(), approach)) stop();
                else if (dog.distanceToSqr(approach) < (plowEnd == null ? 0.3 : 0.09)) {
                    if (plowEnd == null) {
                        Vec3 forward = dog.position().add(dog.getLookAngle().multiply(0.9, 0, 0.9));
                        if (isSnow(forward) && safeSegment(dog.position(), forward)) plowEnd = forward;
                    }
                    stage(SNOW_DIVE);
                } else moveTo(approach, 1.1);
            }
            case SNOW_DIVE -> { if (ticks >= 10) stage(plowEnd == null ? SNOW_POP : SNOW_PLOW); }
            case SNOW_PLOW -> {
                if (plowEnd == null || ticks >= 16 || !isSnow(plowEnd)
                        || !safeSegment(dog.position(), plowEnd) || dog.distanceToSqr(plowEnd) < 0.08)
                    stage(SNOW_POP);
                else moveTo(plowEnd, 0.42);
            }
            case SNOW_POP -> { if (ticks >= 11) stop(); }
        }
    }

    private void moveTo(Vec3 to, double speed) {
        dog.getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
    }

    private void stage(int stage) {
        ticks = 0;
        dog.setWeatherStage(stage);
        if (stage == SNOW_POP && dog.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, dog.getX(), dog.getY() + 0.35, dog.getZ(),
                    18, 0.35, 0.25, 0.35, 0.08);
        }
    }

    public void stop() {
        if (!active()) return;
        approach = plowEnd = null;
        dog.setWeatherStage(NONE);
        dog.getNavigation().stop();
    }

    boolean isSnow(Vec3 at) {
        BlockPos feet = BlockPos.containing(at);
        var level = dog.level();
        var state = level.getBlockState(feet);
        return (state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) <= 3
                || state.isAir() && level.getBlockState(feet.below()).is(Blocks.POWDER_SNOW))
                && safeFooting(feet);
    }

    private boolean safeFooting(BlockPos feet) {
        var level = dog.level();
        var state = level.getBlockState(feet);
        BlockPos floor = feet.below();
        var support = level.getBlockState(floor);
        return (state.isAir() || state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) <= 3)
                && (support.is(Blocks.POWDER_SNOW)
                    || support.isFaceSturdy(level, floor, Direction.UP) && !dog.getType().isBlockDangerous(support))
                && level.getBlockState(feet.above()).isAir() && level.getBlockState(feet.above(2)).isAir();
    }

    boolean safeSegment(Vec3 from, Vec3 to) {
        if (Math.abs(from.y - to.y) > 0.26 || from.distanceToSqr(to) > 36) return false;
        var level = dog.level();
        double radius = dog.getBbWidth() * 0.5;
        var sweep = dog.getBoundingBox().move(from.subtract(dog.position())).expandTowards(to.subtract(from));
        if (!level.getWorldBorder().isWithinBounds(sweep)
                || !level.hasChunksAt(BlockPos.containing(sweep.minX, sweep.minY, sweep.minZ),
                        BlockPos.containing(sweep.maxX, sweep.maxY, sweep.maxZ))) return false;
        int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to) * 4));
        for (int i = 0; i <= steps; ++i) {
            Vec3 point = from.lerp(to, i / (double) steps);
            for (var feet : BlockPos.betweenClosed(BlockPos.containing(point.x - radius, point.y, point.z - radius),
                    BlockPos.containing(point.x + radius, point.y, point.z + radius))) {
                if (!safeFooting(feet)) return false;
            }
        }
        return level.getEntities(dog, sweep.inflate(0.2), e -> e instanceof LivingEntity).isEmpty();
    }
}
