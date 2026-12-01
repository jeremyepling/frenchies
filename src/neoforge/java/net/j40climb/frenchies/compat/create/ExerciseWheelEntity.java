package net.j40climb.frenchies.compat.create;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class ExerciseWheelEntity extends GeneratingKineticBlockEntity implements FrenchieEntity.ExerciseStation {
    private static final int RUN_TICKS = 1200;
    private static final int BREAK_TICKS = 160;
    private UUID runner;
    private String runnerName = "";
    private int cycle;
    private int rpm;
    private int missingTicks;
    private float angle;
    private float clientCapacityPerRpm;

    public ExerciseWheelEntity(BlockPos pos, BlockState state) { super(ExerciseWheel.TYPE.get(), pos, state); }

    @Override public boolean hasRunner(UUID dog) { return dog.equals(runner); }
    @Override public void runnerLeft(UUID dog) {
        if (hasRunner(dog)) release(null);
    }
    @Override public float getGeneratedSpeed() { return rpm; }
    @Override public float calculateAddedStressCapacity() {
        if (level != null && level.isClientSide()) return clientCapacityPerRpm;
        return lastCapacityProvided = (float) CompanionSettings.exerciseWheelCapacity() / CompanionSettings.exerciseWheelRpm();
    }

    void interact(ServerPlayer player, boolean whistle) {
        if (runner != null) {
            var dog = resolveDog(player.level());
            if (dog == null || !dog.isOwnedBy(player)) {
                tell(player, "occupied");
                return;
            }
            release(dog);
            tell(player, "released", dog.getDisplayName());
            return;
        }
        var dog = whistle ? CompanionRoster.selectedNearby(player, worldPosition, 5)
                : player.level().getEntitiesOfClass(FrenchieEntity.class, new AABB(worldPosition).inflate(5),
                        candidate -> candidate.isOwnedBy(player) && candidate.getLeashHolder() == player)
                .stream().min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(Vec3.atCenterOf(worldPosition))))
                .orElse(null);
        if (dog == null) {
            tell(player, "choose");
            return;
        }
        if (!dog.isAlive() || dog.isPassenger() || dog.isBaby() || dog.hasCompanionJob() || dog.hasToyJob()
                || dog.isEscapingDanger() || dog.isLeashed() && dog.getLeashHolder() != player) {
            tell(player, "busy", dog.getDisplayName());
            return;
        }
        var at = Vec3.atBottomCenterOf(worldPosition).add(0, 3 / 16d, 0);
        var space = dog.getBoundingBox().move(at.subtract(dog.position()));
        if (!player.level().noCollision(dog, space) || player.level().containsAnyLiquid(space)) {
            tell(player, "blocked");
            return;
        }
        if (dog.isLeashed()) dog.dropLeash();
        runner = dog.getUUID();
        runnerName = dog.getName().getString();
        cycle = 0;
        dog.assignExerciseWheel(GlobalPos.of(player.level().dimension(), worldPosition));
        dog.setPos(at);
        tickDog(dog);
        notifyUpdate();
        tell(player, "assigned", dog.getDisplayName());
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("frenchies.exercise_wheel." + key, args));
    }

    private FrenchieEntity resolveDog(ServerLevel server) {
        return runner != null && server.getEntity(runner) instanceof FrenchieEntity dog ? dog : null;
    }

    @Override public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) {
            angle = (angle + getSpeed() * 0.3F) % 360;
            return;
        }
        if (runner == null) return;
        var dog = resolveDog(server);
        if (dog == null) {
            // Entities and block entities load independently. Stop the shaft while waiting.
            setRpm(0);
            if (++missingTicks > 200) release(null);
            return;
        }
        missingTicks = 0;
        if (!dog.isAlive() || dog.isPassenger() || dog.isLeashed() || dog.isOnFire() || dog.isInWater()
                || dog.isEscapingDanger() || dog.isOrderedToSit() || dog.isInWall()
                || !GlobalPos.of(server.dimension(), worldPosition).equals(dog.exerciseWheel())
                || !worldPosition.closerToCenterThan(dog.position(), 1.5)) {
            release(dog);
            return;
        }
        cycle = (cycle + 1) % (RUN_TICKS + BREAK_TICKS);
        tickDog(dog);
        setChanged();
    }

    private void tickDog(FrenchieEntity dog) {
        var facing = getBlockState().getValue(ExerciseWheelBlock.HORIZONTAL_FACING);
        float yaw = facing.getClockWise().toYRot();
        dog.setYRot(yaw);
        dog.setYBodyRot(yaw);
        dog.setYHeadRot(yaw);
        dog.getNavigation().stop();
        dog.setPos(Vec3.atBottomCenterOf(worldPosition).add(0, 3 / 16d, 0));
        dog.setDeltaMovement(Vec3.ZERO);
        boolean running = cycle < RUN_TICKS;
        setRpm(running ? CompanionSettings.exerciseWheelRpm() : 0);
        dog.exerciseOnWheel(running ? getSpeed() : 0);
    }

    private void setRpm(int value) {
        if (rpm == value) return;
        rpm = value;
        updateGeneratedRotation();
        notifyUpdate();
    }

    private void release(FrenchieEntity dog) {
        runner = null;
        if (dog != null && level != null && GlobalPos.of(level.dimension(), worldPosition).equals(dog.exerciseWheel()))
            dog.leaveExerciseWheel();
        runnerName = "";
        cycle = 0;
        missingTicks = 0;
        setRpm(0);
        notifyUpdate();
    }

    public float renderAngle(float partialTick) { return angle + partialTick * getSpeed() * 0.3F; }

    @Override public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        tooltip.add(Component.translatable("frenchies.exercise_wheel." + (runner == null ? "empty" :
                rpm == 0 ? "resting" : "running"), runnerName));
        return true;
    }

    @Override protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (runner != null) {
            tag.store("Runner", UUIDUtil.CODEC, runner);
            tag.putString("RunnerName", runnerName);
            tag.putInt("ExerciseCycle", cycle);
        }
        tag.putInt("ExerciseRpm", rpm);
        if (clientPacket) tag.putFloat("ExerciseCapacityPerRpm", calculateAddedStressCapacity());
    }

    @Override protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        runner = tag.read("Runner", UUIDUtil.CODEC).orElse(null);
        runnerName = tag.getStringOr("RunnerName", "");
        cycle = Math.floorMod(tag.getIntOr("ExerciseCycle", 0), RUN_TICKS + BREAK_TICKS);
        rpm = tag.getIntOr("ExerciseRpm", 0);
        if (clientPacket) clientCapacityPerRpm = tag.getFloatOr("ExerciseCapacityPerRpm", 0);
    }
}
