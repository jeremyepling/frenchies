package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders.Interruption;
import net.j40climb.frenchies.common.entity.frenchie.travel.CompanionTravel;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityGoal;
import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpack;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryGoal;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsGoal;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsPlatform;
import net.j40climb.frenchies.common.entity.frenchie.play.BubblePlayGoal;
import net.j40climb.frenchies.common.entity.frenchie.play.FrenchiePlay;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayPose;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayStages;
import net.j40climb.frenchies.common.entity.frenchie.play.ToyPlayGoal;
import net.j40climb.frenchies.common.entity.frenchie.reaction.CompanionReactions;
import net.j40climb.frenchies.common.entity.frenchie.reaction.DangerReaction;
import net.j40climb.frenchies.common.entity.frenchie.reaction.FrenchieAwareness;
import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.common.entity.frenchie.recall.WhistleApproachGoal;
import net.j40climb.frenchies.common.entity.frenchie.rest.BedtimeBuddyGoal;
import net.j40climb.frenchies.common.entity.frenchie.rest.FurnitureVisitGoal;
import net.j40climb.frenchies.common.entity.frenchie.rest.PetBedGoal;
import net.j40climb.frenchies.common.entity.frenchie.travel.CaptainControls;
import net.j40climb.frenchies.common.entity.frenchie.travel.DeathTrackingGoal;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.GlobalPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Util;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.j40climb.frenchies.common.entity.frenchie.rest.PetBedStayGoal;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
//? if neoforge {
import net.neoforged.neoforge.event.EventHooks;
//?}
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class FrenchieEntity extends TamableAnimal {

    public final WalkAnimationState extraRunStride = new WalkAnimationState();
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState swimAnimationState = new AnimationState();
    public final AnimationState sleepAnimationState = new AnimationState();
    public final AnimationState standToSitAnimationState = new AnimationState();
    public final AnimationState sitToStandAnimationState = new AnimationState();
    public final AnimationState sitPoseAnimationState = new AnimationState();
    public final AnimationState standToSleepAnimationState = new AnimationState();
    public final AnimationState sleepToStandAnimationState = new AnimationState();
    private static final EntityDataAccessor<Byte> DANGER_REACTION =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> DANGER_START =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Byte> WEATHER_STAGE =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> WEATHER_START =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Byte> SNOW_LAYER =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> TRICK_STAGE =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> TRICK_STAGE_START =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> BELLY_STAGE =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BELLY_STAGE_START =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private CompanionReactions reactions;
    private FrenchiePlay play;
    private MiningInterestGoal miningInterest;
    private final AdventureContext adventure = new AdventureContext(this);
    private final SwimPose swimPose = new SwimPose();
    private static final EntityDataAccessor<Byte> ADVENTURE_OUTFIT =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> ADVENTURE_FLAGS =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> DRAGON_DUCK_UNTIL =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private static final int FLYING = 1, HEAT = 2, MINING_LIGHT = 4, SWIM_VEST = 8;
    private float fanAngle;
    private float fanStep;
    private long nextDangerReaction;
    private long respondingUntil;
    private long ownerAwaySince = -1;
    public FrenchiePlay play() {
        return play;
    }

    public int trickStage() { return entityData.get(TRICK_STAGE); }
    public long trickStageStart() { return entityData.get(TRICK_STAGE_START); }
    public void setTrickStage(int stage) {
        entityData.set(TRICK_STAGE, stage);
        entityData.set(TRICK_STAGE_START, level().getGameTime());
    }
    public int bellyStage() { return entityData.get(BELLY_STAGE); }
    public long bellyStageStart() { return entityData.get(BELLY_STAGE_START); }
    public void setBellyStage(int stage) {
        entityData.set(BELLY_STAGE, stage);
        entityData.set(BELLY_STAGE_START, level().getGameTime());
    }
    public boolean isBellyRubPose() {
        int stage = bellyStage();
        return stage >= PlayStages.BellyRub.ROLL_OVER && stage <= PlayStages.BellyRub.ROLL_UP;
    }

    private static final EntityDataAccessor<Byte> EXERCISE =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> EXERCISE_RPM =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.FLOAT);
    private GlobalPos exerciseWheel;

    public GlobalPos exerciseWheel() { return exerciseWheel; }
    public boolean runningOnWheel() { return entityData.get(EXERCISE) == 2; }
    public float exerciseRpm() { return entityData.get(EXERCISE_RPM); }

    public void assignExerciseWheel(GlobalPos wheel) {
        beginOwnerOrder();
        exerciseWheel = wheel;
        entityData.set(EXERCISE, (byte) 1);
    }

    public void exerciseOnWheel(float rpm) {
        entityData.set(EXERCISE, rpm != 0 ? (byte) 2 : (byte) 1);
        entityData.set(EXERCISE_RPM, Math.abs(rpm));
    }

    public void leaveExerciseWheel() {
        var previous = exerciseWheel;
        exerciseWheel = null;
        entityData.set(EXERCISE, (byte) 0);
        entityData.set(EXERCISE_RPM, 0F);
        if (previous != null && level() instanceof ServerLevel server && previous.dimension().equals(server.dimension())
                && server.hasChunkAt(previous.pos()) && server.getBlockEntity(previous.pos()) instanceof ExerciseStation station) {
            station.runnerLeft(getUUID());
        }
    }

    private float previousSideSleepAmount;
    private float sideSleepAmount;
    private final FrenchieAwareness awareness = new FrenchieAwareness(this);
    private static final EntityDataAccessor<Long> WARNING_START =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    // 0 = ordinary pose, 1 = approaching the bed, 2 = settled beside the owner
    private static final EntityDataAccessor<Byte> BEDTIME =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);

    public static final EntityDataAccessor<Long> LAST_POSE_CHANGE_TICK =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    public static final EntityDataAccessor<Long> LAST_SLEEP_CHANGE_TICK =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_SLEEPING =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SIDE_SLEEPING =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> JOB =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);
    private static final byte TRACKING = 1;
    private static final byte DELIVERING = 2;
    private static final byte GOING_HOME = 3;
    private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> WAITING_RECIPIENT =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
    private static final EntityDataAccessor<ItemStack> PARCEL = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> BACKPACK = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.ITEM_STACK);
    private final DogBackpack backpack = new DogBackpack(this);
    private static final EntityDataAccessor<Integer> HANDOFF = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> TOY_EARS_UNTIL = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> CELEBRATION_UNTIL = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private static final int CELEBRATION_TICKS = 16;
    private static final EntityDataAccessor<Byte> PLAY_POSE = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> PLAY_POSE_START = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DIG_STAGE = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DIG_STAGE_START = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> HAS_TOY_STICK = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BOOLEAN);

    public PlayPose playPose() {
        return PlayPose.byId(entityData.get(PLAY_POSE));
    }

    public void setPlayPose(PlayPose pose) {
        byte id = (byte) pose.ordinal();
        if (entityData.get(PLAY_POSE) != id) {
            entityData.set(PLAY_POSE_START, level().getGameTime());
            entityData.set(PLAY_POSE, id);
        }
    }

    public float playPoseAge(float partialTick) {
        return level().getGameTime() - entityData.get(PLAY_POSE_START) + partialTick;
    }

    public BubblePlayGoal bubblePlay() {
        return play == null ? null : play.bubbles();
    }

    public boolean canPlay() {
        return play.canPlay();
    }

    public int weatherStage() { return entityData.get(WEATHER_STAGE); }

    public int snowLayer() { return entityData.get(SNOW_LAYER); }

    public void setSnowLayer(int layer) { entityData.set(SNOW_LAYER, (byte) layer); }

    public void setWeatherStage(int stage) {
        entityData.set(WEATHER_STAGE, (byte) stage);
        entityData.set(WEATHER_START, level().getGameTime());
    }

    public float weatherAge(float partialTick) {
        return level().getGameTime() - entityData.get(WEATHER_START) + partialTick;
    }

    public void inviteSnowball(Vec3 at) {
        if (play != null) play.inviteSnowball(at);
    }

    public boolean canParticipateInWeatherPlay() {
        return play.canWatch(true);
    }

    public int handoffPhase() { return entityData.get(HANDOFF); }
    public ItemStack getParcel() { return entityData.get(PARCEL); }
    public void syncParcel(ItemStack parcel) { entityData.set(PARCEL, parcel.copy()); }
    public DogBackpack backpack() { return backpack; }
    public ItemStack backpackAppearance() { return entityData.get(BACKPACK); }

    public void syncBackpack(ItemStack stack) {
        if (!ItemStack.matches(backpackAppearance(), stack)) entityData.set(BACKPACK, stack.copy());
    }

    public void sendBackpackTo(ServerPlayer player) {
        player.connection.send(new ClientboundSetEntityDataPacket(getId(),
                List.of(SynchedEntityData.DataValue.create(BACKPACK, backpackAppearance().copy()))));
    }
    public ItemStack getMouthItem() {
        if (!getParcel().isEmpty()) return getParcel();
        if (!isLogisticsWorking() && holdsFetchedItem()) return getOffhandItem();
        if (!entityData.get(LOGISTICS_CARGO).isEmpty()) return entityData.get(LOGISTICS_CARGO);
        if (!getOffhandItem().isEmpty()) return getOffhandItem();
        if (playPose() == PlayPose.BASKET_CARRY) return new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get());
        return isShowingToyStick() ? new ItemStack(Items.STICK) : ItemStack.EMPTY;
    }

    public boolean isShowingToyStick() {
        return entityData.get(HAS_TOY_STICK) && getParcel().isEmpty() && getOffhandItem().isEmpty()
                && digStage() != PlayStages.Digging.APPROACH && digStage() != PlayStages.Digging.DIG;
    }

    public int digStage() { return entityData.get(DIG_STAGE); }

    public float digStageAge(float partialTick) {
        return level().getGameTime() - entityData.get(DIG_STAGE_START) + partialTick;
    }

    public void setDigStage(int stage) {
        entityData.set(DIG_STAGE, stage);
        entityData.set(DIG_STAGE_START, level().getGameTime());
    }

    public void setHasToyStick(boolean hasStick) { entityData.set(HAS_TOY_STICK, hasStick); }

    public boolean requestDigging(BlockPos broken) {
        return play != null && play.requestDigging(broken);
    }

    public CompanionReactions reactions() {
        return reactions;
    }

    public boolean canRespondToOwner() {
        return isAlive() && !isNoAi() && !isOrderedToSit() && !isPassenger()
                && !isLeashed() && !hasCompanionJob() && !hasToyJob()
                && !adventure.wantsDive() && !waitingAtLava()
                && !respondingToWhistle() && !isEscapingDanger() && !hasBedtimePlan()
                && !isInWater() && !isInLava()
                && dangerReaction() == DangerReaction.NONE && getTarget() == null
                && !isInLove() && !delivery.isDialogOpen();
    }

    public boolean isEscapingDanger() {
        return reactions != null && reactions.isEscapingDanger();
    }

    public boolean hasBedtimePlan() {
        return entityData.get(BEDTIME) != 0;
    }

    private final DeathTrackingGoal trail = new DeathTrackingGoal(this);
    private static final EntityDataAccessor<Byte> EXPLORER_OUTFIT =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> AVOIDING_ENDERMAN =
            SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BOOLEAN);
    private final DeliveryGoal delivery = new DeliveryGoal(this);
    private final LogisticsGoal logistics = new LogisticsGoal(this);
    private static final EntityDataAccessor<Boolean> LOGISTICS_ASSIGNED = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LOGISTICS_ACTIVE = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> LOGISTICS_CARGO = SynchedEntityData.defineId(FrenchieEntity.class, EntityDataSerializers.ITEM_STACK);
    public LogisticsGoal logistics() { return logistics; }
    public boolean hasLogisticsAssignment() { return entityData.get(LOGISTICS_ASSIGNED); }
    public boolean isLogisticsWorking() { return entityData.get(LOGISTICS_ACTIVE); }
    public void syncLogistics(boolean assigned, boolean active, ItemStack cargo) {
        entityData.set(LOGISTICS_ASSIGNED, assigned);
        entityData.set(LOGISTICS_ACTIVE, active);
        entityData.set(LOGISTICS_CARGO, cargo.copy());
    }
    private final AgilityGoal agility = new AgilityGoal(this);
    private final PetBedGoal petBedRest = new PetBedGoal(this);
    private final PetBedStayGoal petBedStay = new PetBedStayGoal(this);
    private final FurnitureVisitGoal furnitureVisit = new FurnitureVisitGoal(this);
    private @Nullable GlobalPos petBed;

    public FrenchieEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
        if (level.dimension() == Level.NETHER && CompanionSettings.lavaReactions()) {
            // Keep walking paths away from fire and lava neighbors, including when following another goal.
            setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, -1);
            setPathfindingMalus(PathType.FIRE, -1);
        }
        if (level instanceof ServerLevel) {
            goalSelector.addGoal(1, petBedStay);
            if (LogisticsPlatform.available()) goalSelector.addGoal(2, logistics);
            goalSelector.addGoal(1, trail);
            goalSelector.addGoal(1, delivery);
            goalSelector.addGoal(3, agility);
            goalSelector.addGoal(5, petBedRest);
            goalSelector.addGoal(7, furnitureVisit);
        }
    }

    public AgilityGoal agility() { return agility; }

    public @Nullable GlobalPos petBed() { return petBed; }

    private boolean adoptionHome;

    public void setAdoptionHome(BlockPos bed) {
        if (isTame()) return;
        setUntamedHome(bed, true);
        setPersistenceRequired();
    }

    public void setVillageHome(BlockPos bed) {
        if (!isTame()) setUntamedHome(bed, false);
    }

    private void setUntamedHome(BlockPos bed, boolean retainOnAdoption) {
        adoptionHome = retainOnAdoption;
        petBed = GlobalPos.of(level().dimension(), bed.immutable());
        setHomeTo(bed.immutable(), 7);
    }

    public static final int PET_BED_ROAM_RADIUS = 8;
    public static final int FOLLOW_START_DISTANCE = 18;
    private boolean stayingAtPetBed;

    public boolean isStayingAtPetBed() { return stayingAtPetBed; }

    private boolean canAssignPetBed(ServerPlayer owner, BlockPos bed) {
        return isTame() && isOwnedBy(owner) && owner.level() == level()
                && bed.closerToCenterThan(position(), PetBedGoal.LOCAL_RANGE)
                && level().hasChunkAt(bed) && level().getBlockState(bed).is(FrenchieRegistry.DOG_BED.get());
    }

    public boolean assignPetBed(ServerPlayer owner, BlockPos bed) {
        if (!canAssignPetBed(owner, bed)) return false;
        leavePetBedStay();
        var selected = GlobalPos.of(level().dimension(), bed.immutable());
        petBed = selected.equals(petBed) ? null : selected;
        return true;
    }

    public boolean canStayAtPetBed(ServerPlayer owner, BlockPos bed) {
        return canAssignPetBed(owner, bed) && !mayBeLeashed() && CompanionOrders.of(this).free();
    }

    public boolean canDismissToBed(ServerPlayer owner) {
        return isOwnedBy(owner) && owner.level() == level() && petBed != null
                && petBed.dimension().equals(level().dimension()) && !mayBeLeashed() && CompanionOrders.of(this).free()
                && (!level().hasChunkAt(petBed.pos()) || level().getBlockState(petBed.pos()).is(FrenchieRegistry.DOG_BED.get()));
    }

    public boolean dismissToBed(ServerPlayer owner) {
        if (!canDismissToBed(owner)) return false;
        BlockPos bed = petBed.pos();
        ServerLevel level = owner.level();
        // Resolve the assigned chunk only when the owner commits the order.
        if (!level.getBlockState(bed).is(FrenchieRegistry.DOG_BED.get())) return false;
        if (!bed.closerToCenterThan(position(), PET_BED_ROAM_RADIUS)) {
            Vec3 landing = CompanionTravel.findLanding(level, bed, null);
            if (landing == null || !level.getWorldBorder().isWithinBounds(BlockPos.containing(landing))) return false;
            CompanionTravel.land(this, landing, getYRot());
        }
        return stayAtPetBed(owner, bed);
    }

    public boolean stayAtPetBed(ServerPlayer owner, BlockPos bed) {
        if (!canStayAtPetBed(owner, bed)) return false;
        petBed = GlobalPos.of(level().dimension(), bed.immutable());
        settleAtPetBed();
        return true;
    }

    /** The roster has already checked the bed, including for an offline owner. */
    public void settleAtPetBed() {
        if (petBed == null || !petBed.dimension().equals(level().dimension())) return;
        beginOwnerOrder();
        stayingAtPetBed = true;
        setHomeTo(petBed.pos(), PET_BED_ROAM_RADIUS);
        CompanionRoster.track(this);
    }

    public void leavePetBedStay() {
        if (!stayingAtPetBed) return;
        stayingAtPetBed = false;
        if (!mayBeLeashed()) clearHome();
        getNavigation().stop();
    }

    @Override
    protected void registerGoals() {
        reactions = new CompanionReactions(this);
        this.goalSelector.addGoal(0, reactions.escapeDanger());
        this.goalSelector.addGoal(0, new FloatGoal(this) {
            @Override
            public boolean canUse() {
                return !isDivingWithOwner() && !play.toy().steeringInWater() && super.canUse();
            }
        });
        this.goalSelector.addGoal(0, reactions.lavaAvoidance());
        if (LogisticsPlatform.available()) this.goalSelector.addGoal(1, new Goal() {
            { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
            @Override public boolean canUse() { return exerciseWheel != null; }
        });
        this.goalSelector.addGoal(1, new WhistleApproachGoal(this));
        this.goalSelector.addGoal(1, new BedtimeBuddyGoal(this));
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(2, reactions.ownerConcern());
        this.goalSelector.addGoal(3, new DiveWithOwnerGoal(this));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.25, this::isFood, false) {
            private boolean canSeekFood() {
                return CompanionOrders.of(FrenchieEntity.this).canStartPlay()
                        && bellyStage() == PlayStages.BellyRub.NONE && !respondingToWhistle()
                        && !play.respondingToPlayerToy() && !play.toy().canAnticipate();
            }
            @Override public boolean canUse() { return canSeekFood() && super.canUse(); }
            @Override public boolean canContinueToUse() { return canSeekFood() && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(4, new AdventureFollowGoal(this));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.25d, FOLLOW_START_DISTANCE, 7f) {
            @Override public boolean canUse() { return !isStayingAtPetBed() && !waitingAtLava() && !isDivingWithOwner() && !play.toy().pursuingNearbyOwner() && super.canUse(); }
            @Override public boolean canContinueToUse() {
                return !isStayingAtPetBed() && !waitingAtLava() && !isDivingWithOwner() && !play.toy().pursuingNearbyOwner() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.25));
        this.play = new FrenchiePlay(this);
        play.registerGoals(goalSelector);
        this.goalSelector.addGoal(7, reactions.quietCompanionship());
        this.miningInterest = new MiningInterestGoal(this);
        this.goalSelector.addGoal(7, miningInterest);
        this.goalSelector.addGoal(8, new RandomStrollGoal(this, 1.0) {
            @Override public boolean canUse() {
                return !waitingAtLava() && !play.bellyInvitationPending() && super.canUse();
            }
            @Override public boolean canContinueToUse() {
                return !waitingAtLava() && !play.bellyInvitationPending() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 10D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 24D)
                //? if >=26.1 {
                .add(Attributes.TEMPT_RANGE, 10D)
                //?}
                .add(Attributes.STEP_HEIGHT, 1.0D)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0D);
    }

    @Override
    public boolean isSwimming() {
        return this.isInWater(); // return true if entity is in water
    }

    //? if >=26.1 {
    @Override
    public boolean canBreatheUnderwater() {
        return true; // Frenchie can breathe underwater to prevent drowning
    }
    //?} else {
    /*@Override protected int decreaseAirSupply(int air) { return air; }
    *///?}

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.WOLF_FOOD);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnData) {
        if (spawnReason == EntitySpawnReason.STRUCTURE && removeTag("frenchies_village_pup")) {
            setVillageHome(blockPosition());
            setPersistenceRequired();
        }
        FrenchieVariant variant = Util.getRandom(FrenchieVariant.values(), this.random);
        this.setVariant(variant);
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(@NotNull ServerLevel level, AgeableMob otherParent) {
        FrenchieVariant variant = Util.getRandom(FrenchieVariant.values(), this.random);
        FrenchieEntity baby = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.BREEDING);
        assert baby != null;
        baby.setVariant(variant);
        return baby;
    }

    /* VARIANT */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOGISTICS_ASSIGNED, false);
        builder.define(LOGISTICS_ACTIVE, false);
        builder.define(LOGISTICS_CARGO, ItemStack.EMPTY);
        builder.define(EXERCISE, (byte) 0);
        builder.define(EXERCISE_RPM, 0F);
        builder.define(VARIANT, 0);
        builder.define(LAST_POSE_CHANGE_TICK, 0L);
        builder.define(LAST_SLEEP_CHANGE_TICK, 0L);
        builder.define(IS_SLEEPING, false);
        builder.define(SIDE_SLEEPING, false);
        builder.define(WARNING_START, (long)-FrenchieAwareness.COOLDOWN_TICKS);
        builder.define(BEDTIME, (byte)0);
        builder.define(HANDOFF, 0);
        builder.define(PARCEL, ItemStack.EMPTY);
        builder.define(BACKPACK, ItemStack.EMPTY);
        builder.define(TOY_EARS_UNTIL, 0L);
        builder.define(CELEBRATION_UNTIL, 0L);
        builder.define(DANGER_REACTION, (byte) 0);
        builder.define(DANGER_START, 0L);
        builder.define(WEATHER_STAGE, (byte) 0);
        builder.define(WEATHER_START, 0L);
        builder.define(SNOW_LAYER, (byte) 0);
        builder.define(PLAY_POSE, (byte) PlayPose.NONE.ordinal());
        builder.define(PLAY_POSE_START, 0L);
        builder.define(DIG_STAGE, PlayStages.Digging.NONE);
        builder.define(DIG_STAGE_START, 0L);
        builder.define(HAS_TOY_STICK, false);
        builder.define(TRICK_STAGE, PlayStages.Trick.NONE);
        builder.define(TRICK_STAGE_START, 0L);
        builder.define(BELLY_STAGE, PlayStages.BellyRub.NONE);
        builder.define(BELLY_STAGE_START, 0L);
        builder.define(JOB, (byte) 0);
        builder.define(AVOIDING_ENDERMAN, false);
        builder.define(WAITING_RECIPIENT, Optional.empty());
        builder.define(ADVENTURE_OUTFIT, (byte) 0);
        builder.define(ADVENTURE_FLAGS, (byte) 0);
        builder.define(DRAGON_DUCK_UNTIL, 0L);
        builder.define(EXPLORER_OUTFIT, (byte) 0);
    }

    public AdventureOutfit adventureOutfit() {
        return AdventureOutfit.byId(entityData.get(ADVENTURE_OUTFIT));
    }

    public int miningLightLevel() {
        return adventureOutfit() == AdventureOutfit.MINING && (entityData.get(ADVENTURE_FLAGS) & MINING_LIGHT) != 0 ? 11 : 0;
    }

    public boolean adventureFlying() { return (entityData.get(ADVENTURE_FLAGS) & FLYING) != 0; }
    boolean adventureHot() { return (entityData.get(ADVENTURE_FLAGS) & HEAT) != 0; }
    public float adventureFanAngle(float partial) { return fanAngle + fanStep * partial; }

    public float diveAmount(float partialTick) { return swimPose.amount(partialTick); }
    boolean useScuba() { return swimPose.useScuba(adventureOutfit() == AdventureOutfit.SCUBA); }

    void syncAdventure(AdventureOutfit outfit, boolean flying, boolean hot, boolean light, boolean swimVest) {
        entityData.set(ADVENTURE_OUTFIT, (byte) outfit.ordinal());
        entityData.set(ADVENTURE_FLAGS, (byte) ((flying && outfit == AdventureOutfit.AVIATOR ? FLYING : 0)
                | (hot && outfit == AdventureOutfit.NETHER ? HEAT : 0) | (light && outfit == AdventureOutfit.MINING ? MINING_LIGHT : 0)
                | (swimVest ? SWIM_VEST : 0)));
    }

    void startDragonDuck(long now) { entityData.set(DRAGON_DUCK_UNTIL, now + 22); }
    public float dragonDuckTime(float partial) { return entityData.get(DRAGON_DUCK_UNTIL) - level().getGameTime() - partial; }

    public boolean isFrightened() { return reactions != null && reactions.isFrightened(); }
    public boolean wantsToDiveWithOwner() {
        return adventure.wantsDive() && canTakeAdventureMovement(explorerOutfit() != ExplorerOutfit.NONE);
    }
    boolean isDivingWithOwner() { return isInWater() && wantsToDiveWithOwner(); }
    public boolean inScubaContext() { return isInWater() && (adventure.wantsDive() || play.toy().steeringInWater()); }
    boolean waitingAtLava() { return adventure.ownerNearLava(); }
    boolean miningWithOwner() { return CompanionSettings.automaticAdventureOutfits() && adventure.mining(); }

    boolean canTakeAdventureMovement() {
        return canTakeAdventureMovement(false);
    }

    private boolean canTakeAdventureMovement(boolean permitMapGuide) {
        return !isStayingAtPetBed() && !unableToMoveToOwner() && (!hasCompanionJob() || permitMapGuide) && !hasToyJob()
                && !hasBedtimePlan() && !isFrenchieSleeping()
                && !respondingToWhistle() && !isEscapingDanger() && !isInLava() && !isOnFire();
    }

    public boolean watchOwnerMine(BlockPos pos) {
        return miningInterest != null && miningInterest.watch(pos);
    }

    public boolean isDelivering() {
        return level().isClientSide() ? entityData.get(JOB) == DELIVERING : delivery.canUse() && !delivery.goingHome();
    }

    public boolean isGoingHome() {
        return level().isClientSide() ? entityData.get(JOB) == GOING_HOME : delivery.goingHome();
    }

    public boolean sendHome(ServerPlayer owner, GlobalPos bed) {
        return delivery.startHome(owner, bed);
    }

    public boolean recallDelivery(ServerPlayer owner) {
        return delivery.recall(owner);
    }

    public boolean isDeathTracking() {
        return level().isClientSide() ? entityData.get(JOB) == TRACKING : trail.isDeathTracking();
    }

    public ExplorerOutfit explorerOutfit() {
        if (!level().isClientSide()) return trail.explorerOutfit();
        return switch (entityData.get(EXPLORER_OUTFIT)) {
            case 1 -> ExplorerOutfit.EXPLORER;
            case 2 -> ExplorerOutfit.PIRATE;
            default -> ExplorerOutfit.NONE;
        };
    }

    public boolean isAvoidingEnderman() {
        return entityData.get(AVOIDING_ENDERMAN);
    }

    public void setAvoidingEnderman(boolean avoiding) {
        entityData.set(AVOIDING_ENDERMAN, avoiding);
    }

    private float endermanLook, oldEndermanLook;

    public float endermanLook(float partialTick) {
        return oldEndermanLook + (endermanLook - oldEndermanLook) * partialTick;
    }

    public interface ExerciseStation {
        boolean hasRunner(java.util.UUID dog);
        void runnerLeft(java.util.UUID dog);
    }

    boolean assignedToWheel() { return entityData.get(EXERCISE) != 0; }

    /** Persistent work. Fetch and agility have their own continuation rules. */
    public boolean hasCompanionJob() {
        return CompanionOrders.persistentJob(this) != CompanionOrders.Job.IDLE;
    }

    public DeliveryGoal delivery() {
        return delivery;
    }

    public void syncCompanionJob() {
        entityData.set(JOB, isDelivering() ? DELIVERING : isGoingHome() ? GOING_HOME : isDeathTracking() ? TRACKING : (byte) 0);
        entityData.set(EXPLORER_OUTFIT, (byte) trail.explorerOutfit().ordinal());
        entityData.set(HANDOFF, delivery.handoffPhase());
        entityData.set(WAITING_RECIPIENT, Optional.ofNullable(delivery.waitingRecipient()).map(EntityReference::of));
    }

    public boolean isWarningFlash() {
        return !isFrenchieSleeping() && FrenchieAwareness.flashing(level().getGameTime() - entityData.get(WARNING_START));
    }

    public long warningStart() {
        return entityData.get(WARNING_START);
    }

    public void startWarning(long now) {
        entityData.set(WARNING_START, now);
    }

    public boolean isBedtimeBuddy() {
        return entityData.get(BEDTIME) == 2;
    }

    public boolean isFrenchieSleeping() {
        return this.entityData.get(IS_SLEEPING);
    }

    public boolean isRestingByPetBed() {
        return stayingAtPetBed ? petBedStay.isResting() : petBedRest.isResting();
    }

    @Override
    public boolean shouldShowName() {
        return super.shouldShowName() || FrenchieStatusIcon.of(this) != null;
    }

    public void setFrenchieSleeping(boolean sleeping) {
        if (sleeping && !isFrenchieSleeping() && !level().isClientSide()) {
            entityData.set(SIDE_SLEEPING, CompanionSettings.sideSleeping() && random.nextBoolean());
        }
        applySleepState(sleeping);
    }

    public boolean usesSideSleepPose() {
        return entityData.get(SIDE_SLEEPING);
    }

    public float sideSleepAmount(float partialTick) {
        return previousSideSleepAmount + partialTick * (sideSleepAmount - previousSideSleepAmount);
    }

    private void applySleepState(boolean sleeping) {
        if (this.entityData.get(IS_SLEEPING) != sleeping) {
            if (!level().isClientSide()) {
                if (sleeping) {
                    play.fallAsleep(goalSelector);
                } else {
                    play.bubbles().wakeUp();
                }
            }
            this.entityData.set(IS_SLEEPING, sleeping);
            this.resetLastSleepChangeTick(this.level().getGameTime());
        }
    }

    private int getTypeVariant() {
        return this.entityData.get(VARIANT);
    }

    public FrenchieVariant getVariant() {
        return FrenchieVariant.byId(this.getTypeVariant());
    }

    public void setVariant(FrenchieVariant variant) {
        this.entityData.set(VARIANT, variant.getId());
    }

    public ToyPlayGoal toyPlay() {
        return play == null ? null : play.toy();
    }

    public boolean hasToyJob() {
        return getOffhandItem().is(FrenchieRegistry.SQUEAKY_TOY.get()) || (play != null && play.toy().hasJob());
    }

    public void perkToyEars() {
        entityData.set(TOY_EARS_UNTIL, level().getGameTime() + 14);
    }

    public float toyEarLift(float partialTick) {
        return Math.clamp((entityData.get(TOY_EARS_UNTIL) - level().getGameTime() - partialTick) / 5f, 0f, 1f);
    }

    /** A visual reaction. It never takes control of the dog's pose or movement on the server. */
    public void celebrate() {
        if (!level().isClientSide() && isAlive() && isTame()) {
            entityData.set(CELEBRATION_UNTIL, level().getGameTime() + CELEBRATION_TICKS);
        }
    }

    public float celebrationBow(float partialTick) {
        float remaining = entityData.get(CELEBRATION_UNTIL) - level().getGameTime() - partialTick;
        float phase = Math.clamp(remaining / CELEBRATION_TICKS, 0f, 1f);
        return 4f * phase * (1f - phase);
    }

    private void checkReunion() {
        if (!isTame() || tickCount % 20 != 0) return;
        LivingEntity owner = getOwner();
        long now = level().getGameTime();
        if (owner == null || distanceToSqr(owner) >= 32 * 32) {
            if (ownerAwaySince < 0) ownerAwaySince = now;
        } else if (distanceToSqr(owner) <= 7 * 7) {
            if (ownerAwaySince >= 0 && now - ownerAwaySince >= 2400) celebrate();
            ownerAwaySince = -1;
        }
    }

    private final CaptainControls captain = new CaptainControls();

    @Override
    protected boolean canRide(Entity vehicle) {
        if (isTame() && vehicle instanceof AbstractBoat boat && !CaptainControls.canJoin(this, boat)) return false;
        return super.canRide(vehicle);
    }

    public boolean hasFlotationVest() {
        return (entityData.get(ADVENTURE_FLAGS) & SWIM_VEST) != 0 || getVehicle() instanceof AbstractBoat boat && boat.isInWater();
    }

    public DangerReaction dangerReaction() {
        DangerReaction reaction = DangerReaction.byId(entityData.get(DANGER_REACTION));
        return dangerReactionAge(0) < reaction.duration ? reaction : DangerReaction.NONE;
    }

    public float dangerReactionAge(float partialTick) {
        return level().getGameTime() - entityData.get(DANGER_START) + partialTick;
    }

    public void reactToDanger(DangerReaction reaction) {
        // A new hit interrupts play even during the animation cooldown. Repeated
        // damage from the same hazard must not reset an escape already underway.
        if (!isEscapingDanger()) interruptFor(Interruption.SURVIVAL);
        long now = level().getGameTime();
        if (now < nextDangerReaction) return;
        nextDangerReaction = now + 60;
        entityData.set(DANGER_START, now);
        entityData.set(DANGER_REACTION, (byte) reaction.ordinal());
    }

    /** Call after validation, before installing the new job or taking a snapshot.
     * Cargo, parcels and toys stay with the activity that owns their recovery. */
    public void interruptFor(Interruption reason) {
        if (exerciseWheel != null) leaveExerciseWheel();
        if (reason.pausesRoute() && logistics.active()) logistics.pause();
        if (reason == Interruption.FRONT_PACK) leavePetBedStay();
        if (reason.replacesMovement() || reason == Interruption.RESTRAINT) {
            if (reason != Interruption.WHISTLE) CompanionRoster.cancelApproach(this);
            respondingUntil = 0;
        }
        if (reason == Interruption.SURVIVAL || reason.replacesMovement()) {
            interruptPlay();
            setFrenchieSleeping(false);
        }
        if (reason.replacesMovement()) {
            delivery.closeDialog();
            if (reason != Interruption.SIT) standUp();
            getNavigation().stop();
        }
    }

    public void beginOwnerOrder() {
        interruptFor(Interruption.NEW_OWNER_ORDER);
    }

    public void interruptPlay() {
        play.interrupt(goalSelector);
        agility.cancel();
        furnitureVisit.stop();
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        CompanionRoster.renamed(this);
    }

    @Override
    public void setTame(boolean tamed, boolean applySideEffects) {
        boolean adopted = tamed && !isTame();
        super.setTame(tamed, applySideEffects);
        if (tamed) {
            if (adopted && petBed != null) {
                if (!adoptionHome || petBed.dimension() != level().dimension()
                        || level().hasChunkAt(petBed.pos()) && !level().getBlockState(petBed.pos()).is(FrenchieRegistry.DOG_BED.get())) {
                    petBed = null;
                }
                adoptionHome = false;
                if (!mayBeLeashed()) clearHome();
                setFrenchieSleeping(false);
            }
            setHealth(getMaxHealth());
            clearFire();
            setTicksFrozen(0);
        }
    }

    @Override
    //? if >=26.1 {
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!isTame()) return super.hurtServer(level, source, damage);
    //?} else {
    /*public boolean hurt(DamageSource source, float damage) {
        if (!isTame()) return super.hurt(source, damage);
        if (level().isClientSide) return false;
    *///?}
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) {
            CompanionRoster.emergency(this);
        } else if (source.is(DamageTypeTags.IS_EXPLOSION)) reactToDanger(DangerReaction.DUCK);
        else if (source.is(DamageTypeTags.IS_FALL)) reactToDanger(DangerReaction.TUMBLE);
        else reactToDanger(DangerReaction.STARTLE);
        return false;
    }

    @Override
    public void die(DamageSource source) {
        if (!isTame() || getOwnerReference() == null) {
            super.die(source);
            return;
        }
        // A mod can invoke die directly without going through the damage handler.
        CompanionRoster.emergency(this);
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        if (!isTame()) return super.causeFallDamage(distance, multiplier, source);
        if (level() instanceof ServerLevel && calculateFallDamage(distance, multiplier) > 0) {
            reactToDanger(DangerReaction.TUMBLE);
        }
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        if (!isTame()) return super.ignoreExplosion(explosion);
        if (level() instanceof ServerLevel && distanceToSqr(explosion.center()) <= Math.pow(2 * explosion.radius(), 2)) {
            reactToDanger(DangerReaction.DUCK);
        }
        return true;
    }

    @Override
    public void setRemainingFireTicks(int ticks) {
        super.setRemainingFireTicks(isTame() ? Math.min(ticks, 0) : ticks);
    }

    @Override
    public boolean canFreeze() {
        return !isTame() && super.canFreeze();
    }

    @Override
    public boolean showVehicleHealth() {
        return !isTame() && super.showVehicleHealth();
    }

    @Override
    public boolean isInvulnerable() {
        // Vanilla combat predicates and the Warden's anger sensor both consult this flag.
        return isTame() || super.isInvulnerable();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return !isTame() && super.canBeHitByProjectile();
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        return !isTame() && super.doHurtTarget(level, target);
    }

    public static boolean isProtectedMobTarget(@Nullable Object target) {
        return target instanceof FrenchieEntity dog && dog.isTame();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isTame() && super.canAttack(target);
    }

    @Override
    //? if <26.3 {
    public void knockback(double power, double x, double z) {
        if (!isTame()) super.knockback(power, x, z);
    //?} else {
    /*public void knockback(double power, double x, double z, DamageSource source, float damage, boolean comesFromEffect) {
        if (!isTame()) super.knockback(power, x, z, source, damage, comesFromEffect);
    *///?}
    }

    @Override
    public boolean isPushable() {
        return !isTame() && super.isPushable();
    }

    @Override
    protected void pushEntities() {
        if (!isTame()) super.pushEntities();
    }

    /* Interact */

    //? if >=26.1 {
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    //?} else {
    /*public @Nullable InteractionResult beforeVanillaInteract(Player player, InteractionHand hand) {
    *///?}
        var result = CompanionInteraction.beforeVanilla(this, player, hand);
        //? if >=26.1 {
        return result != null ? result : super.interact(player, hand, location);
        //?} else {
        /*return result;
        *///?}
    }

    boolean awaitingSignature(Player player) {
        return isAlive() && entityData.get(WAITING_RECIPIENT).filter(ref -> ref.matches(player)).isPresent();
    }

    @Override
    public InteractionResult mobInteract(Player pPlayer, InteractionHand pHand) {
        var result = CompanionInteraction.interact(this, pPlayer, pHand, trail);
        if (result != null) return result;
        ItemStack itemstack = pPlayer.getItemInHand(pHand);
        if (itemstack.is(Items.BONE) && !isTame()) {
            if (level().isClientSide()) {
                return InteractionResult.CONSUME;
            } else {
                if (!pPlayer.getAbilities().instabuild) {
                    itemstack.shrink(1);
                }
                if (canAdopt(pPlayer)) adopt(pPlayer, pHand);
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(pPlayer, pHand);
    }

    public boolean canAdopt(Player player) {
        //? if neoforge {
        if (EventHooks.onAnimalTame(this, player)) return false;
        //?}
        return !isTame();
    }

    public void adopt(Player player, InteractionHand hand) {
        super.tame(player);
        navigation.recomputePath();
        setTarget(null);
        level().broadcastEntityEvent(this, (byte) 7);
        sitDown();
        if (player instanceof ServerPlayer owner) CompanionRoster.tamed(owner, this, hand);
    }

    boolean holdsFetchedItem() {
        return getOffhandItem().is(FrenchieRegistry.SQUEAKY_TOY.get()) || getOffhandItem().is(Items.STICK);
    }

    void returnFetchedItem(Player owner, InteractionHand hand) {
        ItemStack fetched = getOffhandItem();
        setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        owner.setItemInHand(hand, fetched);
        if (fetched.is(FrenchieRegistry.SQUEAKY_TOY.get())) {
            celebrate();
            play.finishedToyPlay();
        }
    }

    public void stopOwnerJob(ServerPlayer owner) {
        if (!canOwnerInteract(owner) || !owner.getMainHandItem().isEmpty()) return;
        if (hasToyJob() && holdsFetchedItem()) returnFetchedItem(owner, InteractionHand.MAIN_HAND);
        trail.cancel();
        sitDown();
        syncCompanionJob();
    }

    public boolean canOwnerInteract(Player owner) {
        return owner.isAlive() && !owner.isSpectator() && isAlive() && owner.level() == level()
                && isTame() && isOwnedBy(owner) && owner.isWithinEntityInteractionRange(this, 0);
    }

    public void cancelForWhistle() {
        cancelForWhistle(false);
    }

    public void cancelForWhistle(boolean keepMap) {
        delivery.cancelForCompanion();
        if (keepMap && explorerOutfit() != ExplorerOutfit.NONE) trail.stop();
        else trail.cancel();
        interruptFor(Interruption.WHISTLE);
        respondingUntil = level().getGameTime() + 60;
        syncCompanionJob();
    }

    public boolean respondingToWhistle() {
        return level().getGameTime() < respondingUntil;
    }

    /* SITTING */
    public boolean isSitting() {
        return this.getPose() == Pose.SITTING;
    }

    public void toggleSitting() {
        if (this.isSitting()) {
            interruptFor(Interruption.FOLLOW);
        } else {
            sitDown();
        }
    }
    public void sitDown() {
        interruptFor(Interruption.SIT);
        leavePetBedStay();
        if (!this.isSitting()) {
            //this.makeSound(SoundEvents.CAMEL_SIT);
            this.setPose(Pose.SITTING);
            this.gameEvent(GameEvent.ENTITY_ACTION);
            this.resetLastPoseChangeTick(this.level().getGameTime());
        }
        setOrderedToSit(true);
        setInSittingPose(true);
    }
    public void standUp() {
        leavePetBedStay();
        if (this.isSitting()) {
            //this.makeSound(SoundEvents.CAMEL_STAND);
            this.setPose(Pose.STANDING);
            this.gameEvent(GameEvent.ENTITY_ACTION);
            this.resetLastPoseChangeTick(this.level().getGameTime());
        }
        setOrderedToSit(false);
        setInSittingPose(false);
    }

    @Override
    //? if >=26.1 {
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
    //?} else {
    /*public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        var output = new ValueOutput(tag, registryAccess());
    *///?}
        logistics.save(output);
        if (exerciseWheel != null) output.store("FrenchieExerciseWheel", GlobalPos.CODEC, exerciseWheel);
        if (stayingAtPetBed) output.putBoolean("FrenchieStayAtPetBed", true);
        if (adoptionHome) output.putBoolean("FrenchieAdoptionHome", true);
        if (petBed != null) output.store("FrenchiePetBed", GlobalPos.CODEC, petBed);
        output.putBoolean("HasToyStick", entityData.get(HAS_TOY_STICK));
        play.save(output);
        if (nextDangerReaction > level().getGameTime()) output.putLong("NextDangerReaction", nextDangerReaction);
        if (ownerAwaySince >= 0) output.putLong("OwnerAwaySince", ownerAwaySince);
        output.putInt("Variant", this.getTypeVariant());
        output.putString("Pose", this.getPose().name());
        output.putBoolean("IsSleeping", this.isFrenchieSleeping());
        if (isFrenchieSleeping() && usesSideSleepPose()) output.putBoolean("SideSleeping", true);
        trail.save(output);
        delivery.save(output);
        backpack.save(output);
        output.putLong("LastPoseChangeTick", this.entityData.get(LAST_POSE_CHANGE_TICK));
        output.putLong("LastSleepChangeTick", this.entityData.get(LAST_SLEEP_CHANGE_TICK));
    }

    @Override
    //? if >=26.1 {
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
    //?} else {
    /*public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        var input = new ValueInput(tag, registryAccess());
    *///?}
        exerciseWheel = LogisticsPlatform.available() ? input.read("FrenchieExerciseWheel", GlobalPos.CODEC).orElse(null) : null;
        entityData.set(EXERCISE, exerciseWheel == null ? (byte) 0 : (byte) 1);
        petBed = input.read("FrenchiePetBed", GlobalPos.CODEC).orElse(null);
        adoptionHome = !isTame() && petBed != null && input.getBooleanOr("FrenchieAdoptionHome", false);
        stayingAtPetBed = isTame() && !isOrderedToSit() && petBed != null
                && petBed.dimension() == level().dimension() && input.getBooleanOr("FrenchieStayAtPetBed", false);
        if (stayingAtPetBed) setHomeTo(petBed.pos(), PET_BED_ROAM_RADIUS);
        if (!isTame() && petBed != null && petBed.dimension() == level().dimension() && !mayBeLeashed()) {
            setHomeTo(petBed.pos(), 7);
        }
        entityData.set(HAS_TOY_STICK, input.getBooleanOr("HasToyStick", false));
        setDigStage(PlayStages.Digging.NONE);
        play.load(input);
        nextDangerReaction = input.getLongOr("NextDangerReaction", 0L);
        ownerAwaySince = input.getLongOr("OwnerAwaySince", -1L);
        trail.load(input);
        delivery.load(input);
        backpack.load(input);
        logistics.load(input);
        if (delivery.canUse() || isDeathTracking() || exerciseWheel != null || isOrderedToSit()) logistics.pause();
        if (delivery.canUse()) trail.cancel();
        syncCompanionJob();
        this.setVariant(FrenchieVariant.byId(input.getIntOr("Variant", 0)));
        // Existing worlds store the uppercase enum name. Preserve all recognized poses.
        Pose savedPose = this.isOrderedToSit() ? Pose.SITTING : Pose.STANDING;
        String poseName = input.getStringOr("Pose", savedPose.name());
        for (Pose pose : Pose.values()) {
            if (pose.name().equalsIgnoreCase(poseName)) {
                savedPose = pose;
                break;
            }
        }
        this.setPose(savedPose);
        boolean sleeping = input.getBooleanOr("IsSleeping", false);
        entityData.set(SIDE_SLEEPING, sleeping && CompanionSettings.sideSleeping() && input.getBooleanOr("SideSleeping", false));
        applySleepState(sleeping);
        long lastPoseChangeTick = input.getLongOr("LastPoseChangeTick", 0L);
        this.entityData.set(LAST_POSE_CHANGE_TICK, lastPoseChangeTick);
        long lastSleepChangeTick = input.getLongOr("LastSleepChangeTick", 0L);
        this.entityData.set(LAST_SLEEP_CHANGE_TICK, lastSleepChangeTick);
    }

    /* Animation */

    @Override
    protected void updateWalkAnimation(float distance) {
        super.updateWalkAnimation(distance);
        // Vanilla caps the gait at one phase unit per tick. Integrate the excess travel
        // separately so normal walking and the special-pose animations keep their timing.
        float excess = Math.clamp(distance * 4F - 1F, 0F, 2F);
        //? if >=26.1 {
        extraRunStride.update(excess, 0.4F, isBaby() ? 3F : 1F);
        //?} else {
        /*extraRunStride.update(excess * (isBaby() ? 3F : 1F), 0.4F);
        *///?}
    }

    @Override
    public void tick() {
        if (isTame() && level() instanceof ServerLevel level) {
            if (getHealth() <= 0 && getOwnerReference() != null) {
                CompanionRoster.emergency(this);
                return;
            }
            if (CompanionRoster.finishPendingDismissal(this, level)) return;
            if ((exerciseWheel != null || logistics.active() || respondingToWhistle()) && (isPassenger() || isLeashed())) {
                interruptFor(Interruption.RESTRAINT);
            } else if ((exerciseWheel != null && !exerciseWheel.dimension().equals(level.dimension()))
                    || (logistics.active() && !logistics.pickup().dimension().equals(level.dimension()))) {
                interruptFor(Interruption.DIMENSION_CHANGE);
            }
            if (exerciseWheel != null && (!exerciseWheel.pos().closerToCenterThan(position(), 3)
                    || level.hasChunkAt(exerciseWheel.pos()) && !(level.getBlockEntity(exerciseWheel.pos())
                            instanceof ExerciseStation station && station.hasRunner(getUUID())))) {
                leaveExerciseWheel();
            }
            trail.validateMapDimension(level);
            reactions.checkFooting(level);
            if (isRemoved()) return;
            if (stayingAtPetBed) {
                if (petBed.dimension() != level.dimension() || level.hasChunkAt(petBed.pos())
                        && !level.getBlockState(petBed.pos()).is(FrenchieRegistry.DOG_BED.get())) {
                    petBed = null;
                    leavePetBedStay();
                } else if (isOrderedToSit() || mayBeLeashed() || isPassenger() || hasCompanionJob()) {
                    leavePetBedStay();
                }
            }
        }
        super.tick();
        if (isRemoved()) return;
        swimPose.tick(isSwimming() && !isPassenger(), isEyeInFluid(FluidTags.WATER));

        if(this.level().isClientSide()) {
            // A newly tracked diver is already mid-stroke. Don't replay water entry for this viewer.
            if (tickCount == 1 && adventureOutfit() == AdventureOutfit.SCUBA) swimPose.startSubmerged();
            oldEndermanLook = endermanLook;
            endermanLook = Math.clamp(endermanLook + (isAvoidingEnderman() ? 0.16F : -0.12F), 0F, 1F);
            idleAnimationState.animateWhen(getPose() == Pose.STANDING && !isInWater()
                    && !isPassenger() && !isFrenchieSleeping() && getSleepTime() >= 20 && getPoseTime() >= 10
                    && !runningOnWheel() && walkAnimation.speed() < 0.05F && playPose() == PlayPose.NONE && hasIdleFooting(), tickCount);

            this.swimAnimationState.animateWhen(this.isInWater(), this.tickCount);

            // Sitting transitions and pose
            handleSittingAnimations();

            // Sleeping transitions and pose
            handleSleepingAnimations();
            tickAdventureParticles();
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            adventure.tick(serverLevel);
            play.tick();
            backpack.sync();
            reactions.observeOwner();
            captain.tick(this);
            if (isTame() && !isRemoved()) CompanionRoster.track(this);
            checkReunion();
            updateSleepState();
            syncCompanionJob();
            awareness.tick();
            play.bubbles().tickSleepySpectator();
        }
    }

    private boolean hasIdleFooting() {
        // A client that starts tracking an already stationary dog can miss its last landing packet.
        return onGround() || (getY() == yo && !level().noCollision(this, getBoundingBox().move(0, -0.01, 0)));
    }

    private void tickAdventureParticles() {
        if (adventureOutfit() == AdventureOutfit.NETHER) {
            fanStep = adventureHot() ? 0.88F : 0.29F;
            fanAngle = (fanAngle + fanStep) % ((float) Math.PI * 2);
        }
        if (isInvisible()) return;
        if (adventureOutfit() == AdventureOutfit.SCUBA && isEyeInFluid(FluidTags.WATER)
                && random.nextInt(26) == 0) {
            var location = getEyePosition().add(getLookAngle().scale(0.18));
            level().addParticle(ParticleTypes.BUBBLE, location.x, location.y, location.z, 0, 0.065, 0);
        } else if (adventureOutfit() == AdventureOutfit.NETHER && random.nextInt(adventureHot() ? 125 : 260) == 0) {
            var location = position().subtract(Vec3.directionFromRotation(0, yBodyRot).scale(getBbWidth() * 0.22));
            level().addParticle(ParticleTypes.POOF, location.x, getY(1.08), location.z, 0, 0.035, 0);
        }
    }

    private void handleSittingAnimations() {
        if (hasBedtimePlan()) {
            standToSitAnimationState.stop();
            sitPoseAnimationState.stop();
            sitToStandAnimationState.stop();
            return;
        }
        boolean sitting = this.isSitting();
        long poseTime = this.getPoseTime();

        if (sitting) {
            // Transitioning from standing to sitting
            if (poseTime < 10L) { // 0.5s = 10 ticks
                this.standToSitAnimationState.startIfStopped(this.tickCount);
                this.sitToStandAnimationState.stop();
                this.sitPoseAnimationState.stop();
            } else {
                // Sitting pose (looping)
                this.standToSitAnimationState.stop();
                this.sitToStandAnimationState.stop();
                this.sitPoseAnimationState.startIfStopped(this.tickCount);
            }
        } else {
            // Transitioning from sitting to standing
            if (poseTime < 10L) { // 0.5s = 10 ticks
                this.sitToStandAnimationState.startIfStopped(this.tickCount);
                this.standToSitAnimationState.stop();
                this.sitPoseAnimationState.stop();
            } else {
                // Standing - all sitting animations off
                this.standToSitAnimationState.stop();
                this.sitToStandAnimationState.stop();
                this.sitPoseAnimationState.stop();
            }
        }
    }

    private void handleSleepingAnimations() {
        boolean sleeping = this.isFrenchieSleeping();
        long sleepTime = this.getSleepTime();
        boolean onSide = sleeping && usesSideSleepPose();
        if (tickCount == 1 && onSide && sleepTime >= 20) sideSleepAmount = 1;
        previousSideSleepAmount = sideSleepAmount;
        sideSleepAmount = onSide ? Math.min(1, sideSleepAmount + 0.05F) : Math.max(0, sideSleepAmount - 0.05F);

        if (sleeping) {
            // Transitioning from standing to sleeping
            if (sleepTime < 20L) { // 1.0s = 20 ticks
                this.standToSleepAnimationState.startIfStopped(this.tickCount);
                this.sleepToStandAnimationState.stop();
                this.sleepAnimationState.stop();
            } else {
                // Sleeping pose (looping)
                this.standToSleepAnimationState.stop();
                this.sleepToStandAnimationState.stop();
                this.sleepAnimationState.startIfStopped(this.tickCount);
            }
        } else {
            // Transitioning from sleeping to standing
            if (sleepTime < 20L) { // 1.0s = 20 ticks
                this.sleepToStandAnimationState.startIfStopped(this.tickCount);
                this.standToSleepAnimationState.stop();
                this.sleepAnimationState.stop();
            } else {
                // Awake - all sleeping animations off
                this.standToSleepAnimationState.stop();
                this.sleepToStandAnimationState.stop();
                this.sleepAnimationState.stop();
            }
        }
    }

    public void resetLastPoseChangeTick(long pLastPoseChangeTick) {
        this.entityData.set(LAST_POSE_CHANGE_TICK, pLastPoseChangeTick);
    }

    public long getPoseTime() {
        return this.level().getGameTime() - this.entityData.get(LAST_POSE_CHANGE_TICK);
    }

    public void resetLastSleepChangeTick(long pLastSleepChangeTick) {
        this.entityData.set(LAST_SLEEP_CHANGE_TICK, pLastSleepChangeTick);
    }

    public long getSleepTime() {
        return this.level().getGameTime() - this.entityData.get(LAST_SLEEP_CHANGE_TICK);
    }


    /* Sleeping */

    private void updateSleepState() {
        if (respondingToWhistle() || isEscapingDanger() || reactions.keepsAwake()
                || dangerReaction() != DangerReaction.NONE) {
            entityData.set(BEDTIME, (byte) 0);
            setFrenchieSleeping(false);
            return;
        }
        var bed = BedtimeBuddyGoal.ownerBed(this);
        boolean settled = bed != null && BedtimeBuddyGoal.besideBed(this, bed);
        if (settled && !isBedtimeBuddy() && getOwner() instanceof ServerPlayer owner) {
            CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.bedtime.settled", getName()));
        }
        entityData.set(BEDTIME, (byte)(settled ? 2 : bed == null ? 0 : 1));
        if (settled) getNavigation().stop();
        setFrenchieSleeping(settled || (bed == null && isRestingByPetBed()));
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.isFrenchieSleeping();
    }

    @Override
    //? if >=26.1 {
    protected void dropEquipment(ServerLevel level) {
        super.dropEquipment(level);
        interruptFor(Interruption.DEATH);
        logistics.dropOnDeath(level);
        delivery.dropOnDeath(level);
        backpack.dropOnDeath(level);
    //?} else {
    /*protected void dropEquipment() {
        super.dropEquipment();
        if (level() instanceof ServerLevel serverLevel) {
            interruptFor(Interruption.DEATH);
            logistics.dropOnDeath(serverLevel);
            delivery.dropOnDeath(serverLevel);
            backpack.dropOnDeath(serverLevel);
        }
    *///?}
    }

    /*
    Sounds
     */

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return level().dimension() == Level.NETHER ? null : SoundEvents.PANDA_AMBIENT;
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.FROG_HURT;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }
}
