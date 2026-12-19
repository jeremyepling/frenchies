package net.j40climb.frenchies.common.entity.frenchie.play;

import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.assistance.DiggingAssistantGoal;
import net.j40climb.frenchies.common.entity.frenchie.assistance.HerdLivestockGoal;
import net.j40climb.frenchies.common.entity.frenchie.reaction.DangerReaction;
import net.j40climb.frenchies.common.entity.frenchie.reaction.FrenchieAwareness;
import net.j40climb.frenchies.common.entity.frenchie.weather.WeatherPlayGoal;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Coordinates play for one Frenchie. Each goal owns its activity and any pending invitation. */
public final class FrenchiePlay {
    private final FrenchieEntity dog;
    private final ToyPlayGoal toy;
    private final TrickGoal trick;
    private final BellyRubGoal bellyRub;
    private final DiggingAssistantGoal digging;
    private final WeatherPlayGoal weather;
    private final BubblePlayGoal bubbles;
    private final SlimeTeaseGoal slime;
    private long nextDangerCheck;
    private boolean dangerNearby;

    public FrenchiePlay(FrenchieEntity dog) {
        this.dog = dog;
        toy = new ToyPlayGoal(dog);
        trick = new TrickGoal(dog);
        bellyRub = new BellyRubGoal(dog);
        digging = new DiggingAssistantGoal(dog);
        weather = new WeatherPlayGoal(dog);
        bubbles = new BubblePlayGoal(dog);
        slime = new SlimeTeaseGoal(dog);
    }

    public void registerGoals(GoalSelector selector) {
        selector.addGoal(3, toy.playerAttention());
        selector.addGoal(4, toy);
        selector.addGoal(3, trick);
        selector.addGoal(4, bellyRub);
        selector.addGoal(5, digging);
        selector.addGoal(5, new HerdLivestockGoal(dog));
        selector.addGoal(6, weather);
        selector.addGoal(3, bubbles);
        selector.addGoal(7, slime);
    }

    boolean ambientPlayActive() { return slime.active() || weather.active(); }

    public boolean respondingToPlayerToy() {
        return bubbles.engaged() || toy.playerAttention().canUse() || toy.hasJob();
    }

    public ToyPlayGoal toy() { return toy; }
    public BubblePlayGoal bubbles() { return bubbles; }
    public boolean requestDigging(BlockPos broken) { return digging.request(broken); }
    public void inviteSnowball(Vec3 impact) { weather.inviteSnowball(impact); }

    public void finishedToyPlay() { trick.afterToyPlay(); }
    public boolean affectionClick(ServerPlayer owner) { return bellyRub.ownerClick(owner); }
    public void cancelAffection() { bellyRub.command(); }
    public boolean bellyInvitationPending() { return bellyRub.invitationPending(); }

    public void tick() {
        weather.observeWeather();
        bellyRub.observeInvitation();
    }

    public void save(ValueOutput output) {
        output.putLong("NextSlimePlay", slime.cooldown());
        digging.save(output);
        weather.save(output);
        output.putLong("NextTrick", trick.cooldown());
        output.putLong("NextBellyInvitation", bellyRub.cooldown());
    }

    public void load(ValueInput input) {
        slime.loadCooldown(input.getLongOr("NextSlimePlay", 0));
        digging.load(input);
        weather.load(input);
        trick.loadCooldown(input.getLongOr("NextTrick", 0));
        bellyRub.loadCooldown(input.getLongOr("NextBellyInvitation", 0));
    }

    boolean interruptedByOtherActivity() {
        return dog.respondingToWhistle() || dog.dangerReaction() != DangerReaction.NONE
                || dog.isEscapingDanger() || dog.reactions().interruptsPlay() || dog.hasBedtimePlan()
                || dog.level().getGameTime() - dog.warningStart() < FrenchieAwareness.WARNING_TICKS;
    }

    // Shared by tricks and affection, including continuation while their own pose is active.
    boolean canPerformTrickOrRub() {
        return dog.isTame() && dog.isAlive() && dog.onGround() && !dog.isFrenchieSleeping()
                && CompanionOrders.of(dog).canStartPlay() && !interruptedByOtherActivity()
                && !dog.delivery().isDialogOpen() && !dog.isInWater() && !dog.isOnFire()
                && !dog.isInLava() && !dog.isFullyFrozen() && dog.getTarget() == null
                && dog.hurtTime == 0 && !dog.isInLove();
    }

    public boolean canPlay() {
        return !weather.active() && !dog.isOrderedToSit() && !dog.isSitting() && !dog.isFrenchieSleeping() && canWatch(false);
    }

    public boolean canWatch(boolean allowWeatherPlay) {
        if (!dog.isAlive() || dog.isNoAi() || interruptedByOtherActivity() || !CompanionOrders.of(dog).free()
                || !allowWeatherPlay && weather.active()
                || dog.trickStage() != PlayStages.Trick.NONE || dog.bellyStage() != PlayStages.BellyRub.NONE
                || dog.isLeashed() || dog.isInLove()
                || dog.isInWater() || dog.isInLava() || dog.isOnFire() || dog.isFullyFrozen() || dog.hurtTime > 0 || dog.getTarget() != null
                || dog.delivery().isDialogOpen()) return false;
        return !dangerNearby();
    }

    boolean dangerNearby() {
        long now = dog.level().getGameTime();
        if (now >= nextDangerCheck) {
            dangerNearby = PlaySafety.dangerNearby(dog);
            nextDangerCheck = now + 4;
        }
        return dangerNearby;
    }

    private boolean canHaveRequest(Goal goal) {
        return goal == bubbles || goal == digging || goal == weather || goal == trick || goal == bellyRub;
    }

    private boolean stopsOnSleep(Goal goal) {
        return canHaveRequest(goal) || goal == slime || goal == dog.reactions().quietCompanionship() || goal instanceof HerdLivestockGoal;
    }

    public void fallAsleep(GoalSelector selector) {
        // Vanilla suspends the selector while asleep, so stop these running goals now.
        stopRunning(selector, this::stopsOnSleep);
        toy.clearAnticipation();
    }

    public void interrupt(GoalSelector selector) {
        weather.clearRequests();
        for (var entry : selector.getAvailableGoals()) {
            Goal goal = entry.getGoal();
            // An invitation, thrown toy or spectator can be pending before the selector starts it.
            boolean pending = goal == toy || goal == toy.playerAttention() || canHaveRequest(goal);
            if (entry.isRunning()) {
                if (pending || goal == dog.reactions().ownerConcern() || stopsOnSleep(goal)) entry.stop();
            } else if (pending) {
                goal.stop();
            }
        }
    }

    private static void stopRunning(GoalSelector selector, Predicate<Goal> shouldStop) {
        for (var goal : selector.getAvailableGoals()) {
            if (goal.isRunning() && shouldStop.test(goal.getGoal())) goal.stop();
        }
    }
}
