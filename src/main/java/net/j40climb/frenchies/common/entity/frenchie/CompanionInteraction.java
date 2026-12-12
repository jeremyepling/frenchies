package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityBatonItem;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsInteraction;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayStages;
import net.j40climb.frenchies.common.entity.frenchie.travel.DeathTrackingGoal;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.j40climb.frenchies.common.item.DogTreatItem;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Null delegates to vanilla. PASS explicitly leaves the other hand available. */
final class CompanionInteraction {
    private CompanionInteraction() {}

    static @Nullable InteractionResult beforeVanilla(FrenchieEntity dog, Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty()) {
            if (player.isShiftKeyDown() && dog.isOwnedBy(player)) {
                if (player instanceof ServerPlayer owner) OwnerMenu.open(owner, dog);
                return InteractionResult.SUCCESS;
            }
            var offhand = player.getOffhandItem();
            if (offhand.getItem() instanceof DogTreatItem || LogisticsInteraction.wrench(offhand)
                    || offhand.is(FrenchieRegistry.FRENCHIE_WHISTLE.get())
                    || offhand.is(FrenchieRegistry.AGILITY_BATON.get())
                    || dog.backpack().claimsInteraction(player, InteractionHand.OFF_HAND)) return InteractionResult.PASS;
        }
        if (player.getItemInHand(hand).is(FrenchieRegistry.FRENCHIE_WHISTLE.get())) {
            return useHeldItem(dog, player, hand);
        }
        // Accept before vanilla mob interactions can consume a held name tag, lead or other item.
        if (dog.awaitingSignature(player)) {
            if (player instanceof ServerPlayer recipient) dog.delivery().accept(recipient);
            return InteractionResult.SUCCESS;
        }
        var backpackResult = dog.backpack().interact(player, hand);
        if (backpackResult.consumesAction()) return backpackResult;
        return null;
    }

    private static InteractionResult useHeldItem(FrenchieEntity dog, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        var result = stack.getItem().use(dog.level(), player, hand);
        //? if >=26.1 {
        return result;
        //?} else {
        /*return result.getResult();
        *///?}
    }

    static @Nullable InteractionResult interact(FrenchieEntity dog, Player player, InteractionHand hand, DeathTrackingGoal trail) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.OFF_HAND && stack.isEmpty() && !player.getMainHandItem().isEmpty()) return null;
        if (stack.getItem() instanceof DogTreatItem treat) return treat.feed(dog, player, hand);
        var logistics = LogisticsInteraction.dog(player, hand, dog);
        if (logistics != InteractionResult.PASS) return logistics;
        boolean owned = dog.isTame() && dog.isOwnedBy(player);
        if (owned && !player.isShiftKeyDown() && stack.isEmpty() && dog.holdsFetchedItem()) {
            if (!dog.level().isClientSide()) dog.returnFetchedItem(player, hand);
            return InteractionResult.SUCCESS;
        }
        if (owned) {
            if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && !player.isShiftKeyDown()) {
                if (dog.level().isClientSide() && dog.bellyStage() != PlayStages.BellyRub.NONE
                        || player instanceof ServerPlayer owner && dog.play().affectionClick(owner)) return InteractionResult.SUCCESS;
            } else if (dog.bellyStage() != PlayStages.BellyRub.NONE && !dog.level().isClientSide()) {
                dog.play().cancelAffection();
            }
        }
        if (stack.getItem() instanceof AgilityBatonItem baton) return baton.useOnDog(player, stack, dog);
        var input = classify(dog, stack);
        if (input == Input.TOY) return useHeldItem(dog, player, hand);
        if (dog.isPassenger() && input != Input.MAP) return InteractionResult.SUCCESS;
        if (!owned) return null;
        if (hand == InteractionHand.MAIN_HAND && input == Input.EMPTY
                && deferToOffhand(classify(dog, player.getOffhandItem()), dog.hasCompanionJob(),
                        dog.explorerOutfit() != ExplorerOutfit.NONE || dog.isLogisticsWorking())) {
            return InteractionResult.PASS;
        }
        if (!isOrder(input, hand == InteractionHand.MAIN_HAND, dog.hasCompanionJob())) return null;
        if (dog.level().isClientSide()) return InteractionResult.SUCCESS;
        if (input == Input.EMPTY && !dog.hasCompanionJob() && !dog.delivery().hasParcel()) {
            dog.delivery().closeDialog();
            dog.toggleSitting();
            tell(dog, player, dog.isOrderedToSit() ? "sit" : "follow");
        } else if (player instanceof ServerPlayer owner) {
            order(dog, owner, hand, input, trail);
        }
        return InteractionResult.SUCCESS;
    }

    enum Input { EMPTY, MAP, COMPASS, BUNDLE, TOY, FOOD, OTHER }

    private static Input classify(FrenchieEntity dog, ItemStack stack) {
        if (stack.isEmpty()) return Input.EMPTY;
        if (stack.is(Items.FILLED_MAP)) return Input.MAP;
        if (stack.is(Items.RECOVERY_COMPASS) || stack.is(Items.COMPASS) && !stack.has(DataComponents.LODESTONE_TRACKER)) return Input.COMPASS;
        if (stack.getItem() instanceof BundleItem) return Input.BUNDLE;
        if (stack.is(FrenchieRegistry.SQUEAKY_TOY.get()) || stack.is(FrenchieRegistry.BUBBLE_TOY.get())) return Input.TOY;
        return dog.isFood(stack) ? Input.FOOD : Input.OTHER;
    }

    static boolean deferToOffhand(Input offhand, boolean busy, boolean guidingOrHauling) {
        return switch (offhand) {
            case MAP -> true;
            case COMPASS -> !busy || guidingOrHauling;
            case BUNDLE, TOY, FOOD -> !busy;
            default -> false;
        };
    }

    static boolean isOrder(Input input, boolean main, boolean busy) {
        return switch (input) {
            case EMPTY -> main || busy;
            case MAP, COMPASS, BUNDLE -> true;
            default -> false;
        };
    }

    private static void order(FrenchieEntity dog, ServerPlayer owner, InteractionHand hand, Input input, DeathTrackingGoal trail) {
        boolean empty = input == Input.EMPTY;
        if (dog.exerciseWheel() != null) {
            if (empty) dog.leaveExerciseWheel();
            tell(dog, owner, empty ? "follow" : "busy");
            return;
        }
        var delivery = dog.delivery();
        delivery.closeDialog();
        if (delivery.hasParcel() && !delivery.canUse()) {
            if (empty) delivery.collect(owner, hand);
            else CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.whistle.collect", dog.getName()));
        } else if (input == Input.MAP) {
            if (delivery.canUse() || dog.hasToyJob() || dog.agility().isActive()) {
                tell(dog, owner, "busy");
                return;
            }
            dog.logistics().pause();
            trail.useMap(owner, owner.getItemInHand(hand));
            dog.syncCompanionJob();
        } else if (input == Input.COMPASS && !delivery.canUse() && !dog.isDeathTracking()
                && !dog.agility().isActive() && !dog.hasToyJob()) {
            dog.logistics().pause();
            trail.startTracking(owner);
            dog.syncCompanionJob();
        } else if (dog.hasCompanionJob()) {
            if (!empty) tell(dog, owner, "busy");
            else if (delivery.canUse()) delivery.collect(owner, hand);
            else {
                if (dog.isLogisticsWorking()) dog.logistics().pause();
                trail.cancel();
                dog.sitDown();
                dog.syncCompanionJob();
                tell(dog, owner, "cancel");
            }
        } else if (!empty && !CompanionOrders.of(dog).free()) {
            tell(dog, owner, "busy");
        } else if (input == Input.BUNDLE) {
            delivery.openDialog(owner, hand);
        }
    }

    private static void tell(FrenchieEntity dog, Player owner, String key) {
        CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.order." + key, dog.getName()));
    }
}
