package net.j40climb.frenchies.common.entity.frenchie.play;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=26.1 {
import net.minecraft.world.entity.InterpolationHandler;
//?}
//? if >=26.3 {
/*import net.minecraft.world.entity.LinearInterpolationHandler;
*///?}
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A short-lived, server-owned toy bubble. It has no hit, push or persistence behavior. */
public final class PlayBubbleEntity extends Entity {
    private static final EntityDataAccessor<Integer> NOSE_DOG =
            SynchedEntityData.defineId(PlayBubbleEntity.class, EntityDataSerializers.INT);
    //? if >=26.1 && <26.3 {
    private final InterpolationHandler interpolation = new InterpolationHandler(this, 2);
    //?}
    private long expiresAt;
    private double floatHeight = Double.NaN;
    private int claimant = -1;
    private long landedAt;

    public PlayBubbleEntity(EntityType<? extends PlayBubbleEntity> type, Level level) {
        super(type, level);
        expiresAt = level.getGameTime() + 100 + getRandom().nextInt(21);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(NOSE_DOG, -1);
    }

    public int noseDogId() {
        return entityData.get(NOSE_DOG);
    }

    // A distant hunter needs time to reach the puff and work through it. Unattended
    // bubbles retain their short lifetime and natural downward drift.
    void keepAfloat() {
        if (!Double.isNaN(floatHeight)) return;
        floatHeight = getY();
        expiresAt = level().getGameTime() + BubblePlayGoal.CHASE_TICKS;
    }

    boolean claim(FrenchieEntity dog) {
        if (claimant != -1 || !isAlive()) return false;
        claimant = dog.getId();
        return true;
    }

    void release(FrenchieEntity dog) {
        if (claimant != dog.getId()) return;
        claimant = -1;
        if (noseDogId() != -1) pop(false);
    }

    public static boolean basketBubble(FrenchieEntity dog) {
        var level = dog.level();
        if (!(level instanceof ServerLevel)
                || level.getEntitiesOfClass(PlayBubbleEntity.class, dog.getBoundingBox().inflate(16)).size() >= 6) return false;
        var bubble = new PlayBubbleEntity(net.j40climb.frenchies.setup.FrenchieRegistry.PLAY_BUBBLE.get(), level);
        bubble.claim(dog);
        bubble.settleOn(dog);
        return level.noBlockCollision(bubble, bubble.getBoundingBox()) && level.addFreshEntity(bubble);
    }

    void settleOn(FrenchieEntity dog) {
        landedAt = level().getGameTime();
        entityData.set(NOSE_DOG, dog.getId());
        setDeltaMovement(Vec3.ZERO);
        setPos(nosePosition(dog));
    }

    // Match the scale and limited head yaw of the rendered adult and puppy muzzles.
    public static Vec3 nosePosition(FrenchieEntity dog) {
        double scale = dog.isBaby() ? 0.5 : 1.0;
        float yaw = dog.yBodyRot + Math.clamp(Mth.wrapDegrees(dog.getYHeadRot() - dog.yBodyRot), -30F, 30F);
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        double lift = dog.playPose().bubbleLift(dog.playPoseAge(0));
        return dog.position().add(forward.scale((0.47 - 0.30 * lift) * scale))
                .add(0, (0.48 + 0.30 * lift) * scale, 0);
    }

    @Override
    public void tick() {
        super.tick();
        //? if >=26.1 && <26.3 {
        if (level().isClientSide()) {
            interpolation.interpolate();
            return;
        }
        //?} else {
        /*if (level().isClientSide()) return;
        *///?}
        if (noseDogId() != -1) {
            if (level().getGameTime() - landedAt > 18 || !(level().getEntity(noseDogId()) instanceof FrenchieEntity dog) || !dog.isAlive()) {
                pop(false);
            } else {
                setPos(nosePosition(dog));
            }
        } else if (level().getGameTime() >= expiresAt) {
            pop(false);
        } else {
            Vec3 velocity = getDeltaMovement();
            // The puff slows while each bubble bobs and circles gently on its way down.
            double phase = tickCount * 0.12 + getId() * 0.6;
            Vec3 drift = velocity.add(Math.cos(phase) * 0.019,
                    Math.sin(phase * 1.35) * 0.018, Math.sin(phase) * 0.019);
            if (!Double.isNaN(floatHeight)) {
                // Keep the bob, but ease back toward the original height between jumps.
                drift = drift.add(0, (floatHeight - getY()) * 0.06, 0);
            }
            if (!level().noBlockCollision(this, getBoundingBox().move(drift)) || isInWater()) {
                pop(false);
            } else {
                setPos(position().add(drift));
                setDeltaMovement(velocity.x * 0.974, Math.max(-0.008, velocity.y * 0.96 - 0.00065), velocity.z * 0.974);
            }
        }
    }

    void pop(boolean touched) {
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 0.07, getZ(), 3, 0.07, 0.06, 0.07, 0);
        if (touched) level.playSound(null, blockPosition(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                SoundSource.NEUTRAL, 0.26F, 1.3F);
        discard();
    }

    //? if >=26.1 && <26.3 {
    @Override public InterpolationHandler getInterpolation() { return interpolation; }
    //?} else if >=26.3 {
    /*@Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this, 2);
    }
    *///?}
    //? if >=26.1 {
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
    //?} else {
    /*@Override public boolean hurt(DamageSource source, float damage) { return false; }
    *///?}
    //? if >=26.1 {
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    //?} else {
    /*@Override protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {}
    *///?}
    //? if >=26.1 {
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    //?} else {
    /*@Override protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {}
    *///?}
}
