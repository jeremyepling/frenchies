package net.j40climb.frenchies.common.entity.frenchie.weather;

import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.common.entity.frenchie.play.PlaySafety;

import static net.j40climb.frenchies.common.entity.frenchie.play.PlayStages.Weather.*;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Cosmetic weather play. Every movement is bounded and checked before it starts. */
public final class WeatherPlayGoal extends Goal {
    private final FrenchieEntity dog;
    private final SnowPlay snow;
    private final WeatherExposure exposure = new WeatherExposure();
    private Precipitation shakeMaterial = Precipitation.RAIN;
    private long nextHeatSample;
    private boolean warm;
    private int swimTicks;
    private int dryTicks;
    private int ticks;
    private long nextDrying;
    private long nextSnow;
    private long nextSnowScan;
    private boolean dryingRequested;
    private long dryingRequestUntil;
    private boolean startDrying;
    private @Nullable Vec3 snowInterest;
    private long snowInterestUntil;
    private @Nullable Vec3 target;
    private @Nullable Vec3 dragEnd;

    public WeatherPlayGoal(FrenchieEntity dog) {
        this.dog = dog;
        snow = new SnowPlay(dog);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    public static Precipitation precipitationAt(net.minecraft.world.level.Level level, BlockPos pos) {
        //? if >=26.1 {
        return level.precipitationAt(pos);
        //?} else {
        /*if (!level.isRaining() || !level.canSeeSky(pos)
                || level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY()) return Precipitation.NONE;
        return level.getBiome(pos).value().getPrecipitationAt(pos);
        *///?}
    }

    public void observeWeather() {
        if ((dog.tickCount + dog.getId()) % WeatherExposure.SAMPLE_TICKS == 0) {
            long now = dog.level().getGameTime();
            boolean enabled = CompanionSettings.weatherReactions();
            Precipitation precipitation = enabled && !dog.isInWater()
                    ? precipitationAt(dog.level(), BlockPos.containing(dog.getEyePosition())) : Precipitation.NONE;
            if (precipitation == Precipitation.SNOW && !CompanionSettings.snowAccumulation()) {
                precipitation = Precipitation.NONE;
            }
            if (now >= nextHeatSample && (exposure.snowy() || precipitation == Precipitation.SNOW)) {
                warm = nearHeat();
                nextHeatSample = now + 20;
            }
            exposure.sample(precipitation, warm, now, dog.getRandom());
            syncSnowLayer();
        }
        if (dryingRequested && dog.level().getGameTime() > dryingRequestUntil) dryingRequested = false;
        if (dog.isPassenger()) { swimTicks = dryTicks = 0; return; }
        if (dog.isInWater()) {
            ++swimTicks;
            dryTicks = 0;
        } else if (swimTicks > 0 && ++dryTicks >= 8) {
            if (swimTicks >= 35 && dog.level().getGameTime() >= nextDrying) {
                dryingRequested = true;
                dryingRequestUntil = dog.level().getGameTime() + 60;
            }
            swimTicks = dryTicks = 0;
        }
    }

    private void syncSnowLayer() {
        dog.setSnowLayer(CompanionSettings.weatherReactions() && CompanionSettings.snowAccumulation() && CompanionSettings.visibleSnow()
                ? exposure.snowLayer() : 0);
    }

    private boolean nearHeat() {
        if (dog.isOnFire() || dog.isInLava()) return true;
        BlockPos feet = dog.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 1, 1))) {
            if (!dog.level().hasChunkAt(pos)) continue;
            var state = dog.level().getBlockState(pos);
            if (state.getFluidState().is(FluidTags.LAVA) || state.is(BlockTags.FIRE)
                    || CampfireBlock.isLitCampfire(state) || state.is(Blocks.MAGMA_BLOCK)) return true;
        }
        return false;
    }

    public void inviteSnowball(Vec3 impact) {
        if (dog.level().getGameTime() < nextSnow || active() || !available()
                || dog.distanceToSqr(impact) > 36 || ownerTooFar(impact)) return;
        Vec3 candidate = snowSpotNear(impact);
        if (candidate != null) {
            snowInterest = candidate;
            snowInterestUntil = dog.level().getGameTime() + 30;
        }
    }

    public boolean active() { return dog.weatherStage() != NONE; }

    public void interrupt() {
        dryingRequested = false;
        snowInterest = null;
        stop();
    }

    private boolean available() {
        return dog.canParticipateInWeatherPlay() && dog.playPose() == PlayPose.NONE
                && !dog.isOrderedToSit() && !dog.isSitting()
                && !dog.isFrenchieSleeping() && !dog.isPassenger() && !dog.isInWater()
                && dog.onGround();
    }

    private boolean ownerTooFar(Vec3 at) {
        LivingEntity owner = dog.getOwner();
        return owner != null && owner.distanceToSqr(at) > 100;
    }

    @Override
    public boolean canUse() {
        long now = dog.level().getGameTime();
        if (!available()) return false;
        if (dryingRequested) {
            dryingRequested = false;
            startDrying = true;
            shakeMaterial = Precipitation.RAIN;
            nextDrying = now + 1800;
            target = dog.getRandom().nextInt(3) == 0 ? grassSpot() : null;
            return true;
        }
        if (CompanionSettings.weatherReactions()) {
            Precipitation material = exposure.readyToShake(now);
            if (material != Precipitation.NONE) {
                startDrying = true;
                shakeMaterial = material;
                target = null;
                return true;
            }
        }
        if (now < nextSnow || !dog.getNavigation().isDone()) return false;
        startDrying = false;
        if (snowInterest != null) {
            if (now > snowInterestUntil) { snowInterest = null; return false; }
            target = snowInterest;
            snowInterest = null;
            return snow.isSnow(target) && snow.safeSegment(dog.position(), target);
        }
        if (now < nextSnowScan) return false;
        nextSnowScan = now + 100 + dog.getRandom().nextInt(80);
        if (dog.getRandom().nextInt(8) != 0) return false;
        target = snowSpotNear(dog.position());
        return target != null && !ownerTooFar(target);
    }

    @Override
    public boolean canContinueToUse() {
        return active() && dog.canParticipateInWeatherPlay() && !dog.isOrderedToSit() && !dog.isSitting()
                && !dog.isFrenchieSleeping() && !dog.isPassenger() && !dog.isInWater()
                && dog.onGround() && ticks < 130;
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void start() {
        dog.getNavigation().stop();
        if (!startDrying && target != null && snow.isSnow(target)) {
            nextSnow = dog.level().getGameTime() + 2200 + dog.getRandom().nextInt(1200);
            snow.start(target);
        } else stage(SHAKE);
    }

    @Override
    public void tick() {
        if (snow.active()) {
            snow.tick();
            return;
        }
        ++ticks;
        switch (dog.weatherStage()) {
            case SHAKE -> {
                if (ticks == 6 && dog.level() instanceof ServerLevel level) {
                    exposure.shake(level.getGameTime(), dog.getRandom());
                    syncSnowLayer();
                    level.sendParticles(shakeMaterial == Precipitation.SNOW ? ParticleTypes.SNOWFLAKE : ParticleTypes.SPLASH,
                            dog.getX(), dog.getY() + dog.getBbHeight() * 0.7, dog.getZ(),
                            14, 0.25, 0.12, 0.25, 0.05);
                }
                if (ticks >= 18) stage(target != null ? GRASS_APPROACH : NONE);
            }
            case GRASS_APPROACH -> {
                if (target == null || ticks >= 35 || !PlaySafety.clearGroundSegment(dog, dog.position(), target))
                    stage(NONE);
                else if (dog.distanceToSqr(target) < 0.22) stage(GRASS_SHOULDER);
                else moveTo(target, 1.1);
            }
            case GRASS_SHOULDER -> { if (ticks >= 9) stage(GRASS_ROLL); }
            case GRASS_ROLL -> {
                if (ticks >= 28) {
                    Vec3 forward = dog.position().add(dog.getLookAngle().multiply(0.75, 0, 0.75));
                    dragEnd = PlaySafety.clearGroundSegment(dog, dog.position(), forward) ? forward : null;
                    stage(dragEnd == null ? NONE : GRASS_DRAG);
                }
            }
            case GRASS_DRAG -> {
                if (dragEnd == null || ticks >= 17 || !PlaySafety.clearGroundSegment(dog, dog.position(), dragEnd))
                    stage(NONE);
                else if (dog.distanceToSqr(dragEnd) < 0.08) stage(NONE);
                else moveTo(dragEnd, 0.38);
            }
        }
    }

    private void moveTo(Vec3 to, double speed) {
        dog.getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
    }

    private void stage(int stage) {
        ticks = 0;
        dog.setWeatherStage(stage);
        if (stage == GRASS_ROLL || stage == GRASS_DRAG)
            dog.getNavigation().stop();
    }

    private @Nullable Vec3 grassSpot() {
        for (int radius = 0; radius <= 2; ++radius) {
            for (int x = -radius; x <= radius; ++x) for (int z = -radius; z <= radius; ++z) {
                Vec3 candidate = new Vec3(Math.floor(dog.getX()) + x + 0.5, dog.getY(),
                        Math.floor(dog.getZ()) + z + 0.5);
                BlockPos floor = BlockPos.containing(candidate).below();
                if ((dog.level().getBlockState(floor).is(Blocks.GRASS_BLOCK)
                        || dog.level().getBlockState(floor).is(Blocks.MOSS_BLOCK))
                        && PlaySafety.clearGroundSegment(dog, dog.position(), candidate)) return candidate;
            }
        }
        return null;
    }

    private @Nullable Vec3 snowSpotNear(Vec3 interest) {
        BlockPos center = BlockPos.containing(interest);
        for (int radius = 0; radius <= 2; ++radius) {
            for (int x = -radius; x <= radius; ++x) for (int z = -radius; z <= radius; ++z) {
                BlockPos pos = new BlockPos(center.getX() + x, (int) Math.floor(dog.getY()), center.getZ() + z);
                var state = dog.level().getBlockState(pos);
                if (!state.is(Blocks.SNOW)) continue;
                Vec3 candidate = new Vec3(pos.getX() + 0.5,
                        pos.getY() + (state.getValue(SnowLayerBlock.LAYERS) - 1) / 8.0, pos.getZ() + 0.5);
                if (snow.isSnow(candidate) && snow.safeSegment(dog.position(), candidate)) return candidate;
            }
        }
        return null;
    }

    @Override
    public void stop() {
        snow.stop();
        dog.setWeatherStage(NONE);
        dog.getNavigation().stop();
        target = dragEnd = null;
    }

    public void save(ValueOutput output) {
        exposure.save(output);
        output.putLong("NextWeatherDrying", nextDrying);
        output.putLong("NextWeatherSnow", nextSnow);
    }

    public void load(ValueInput input) {
        exposure.load(input);
        syncSnowLayer();
        nextDrying = input.getLongOr("NextWeatherDrying", 0);
        nextSnow = input.getLongOr("NextWeatherSnow", 0);
        dryingRequested = false;
        snowInterest = null;
        dog.setWeatherStage(NONE);
    }
}
