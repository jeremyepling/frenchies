package net.j40climb.frenchies.common.entity.frenchie.recall;

import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.common.entity.frenchie.StackRecovery;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpackIntegration;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsInteraction;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsPlatform;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.delivery.CourierTrips;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryDialog;
import net.j40climb.frenchies.common.entity.frenchie.delivery.DeliveryGoal;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

public final class FrenchieCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LogisticsInteraction.register(dispatcher);
        var dogArgument = Commands.argument("dog", UuidArgument.uuid());
        for (var action : OwnerMenu.Action.values()) {
            if ((action == OwnerMenu.Action.OPEN_BACKPACK || action == OwnerMenu.Action.REMOVE_BACKPACK)
                    && !DogBackpackIntegration.enabled()) continue;
            if ((action == OwnerMenu.Action.PAUSE_JOB || action == OwnerMenu.Action.RESUME_JOB)
                    && !LogisticsPlatform.available()) continue;
            var choice = Commands.literal(action.commandKey());
            if (action == OwnerMenu.Action.CLEAR_ROUTE) {
                choice.then(Commands.argument("route", UuidArgument.uuid()).executes(ctx -> {
                    var owner = ctx.getSource().getPlayerOrException();
                    var id = UuidArgument.getUuid(ctx, "dog");
                    if (!(owner.level().getEntity(id) instanceof FrenchieEntity dog)
                            || !dog.logistics().acceptsClear(UuidArgument.getUuid(ctx, "route"))) return 0;
                    return OwnerMenu.respond(owner, id, action);
                }));
            } else {
                choice.executes(ctx -> OwnerMenu.respond(ctx.getSource().getPlayerOrException(), UuidArgument.getUuid(ctx, "dog"), action));
            }
            dogArgument.then(choice);
        }
        dispatcher.register(Commands.literal("frenchie")
                .then(Commands.literal("owner").then(dogArgument))
                .then(Commands.literal("recover").executes(ctx -> StackRecovery.recover(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("packed").executes(ctx -> OwnerMenu.openPacked(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("whistle").executes(ctx -> CompanionRoster.replaceWhistle(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("select").executes(ctx -> CompanionRoster.list(ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("dog", UuidArgument.uuid()).executes(ctx ->
                                CompanionRoster.select(ctx.getSource().getPlayerOrException(),
                                        UuidArgument.getUuid(ctx, "dog")) ? 1 : 0)))
                .then(Commands.literal("home").executes(ctx -> {
                    var owner = ctx.getSource().getPlayerOrException();
                    var dog = nearbyDog(owner);
                    if (dog == null) {
                        DeliveryGoal.tell(owner, "no_nearby_dog");
                        return 0;
                    }
                    var bed = DeliveryDialog.ownerBed(owner);
                    if (bed == null) {
                        DeliveryGoal.tell(owner, "no_bed");
                        return 0;
                    }
                    return dog.sendHome(owner, bed) ? 1 : 0;
                }))
                .then(Commands.literal("recall").executes(ctx -> {
                    var owner = ctx.getSource().getPlayerOrException();
                    if (!DeliveryGoal.available(owner)) return 0;
                    int count = CourierTrips.recall(owner);
                    DeliveryGoal.tell(owner, count > 0 ? "recall_called" : "recall_none");
                    return count;
                })));
    }

    private static @Nullable FrenchieEntity nearbyDog(ServerPlayer owner) {
        if (!DeliveryGoal.available(owner)) return null;
        return owner.level().getEntitiesOfClass(FrenchieEntity.class, owner.getBoundingBox().inflate(12),
                dog -> dog.isAlive() && dog.isOwnedBy(owner) && CompanionOrders.of(dog).free() && owner.distanceToSqr(dog) <= 144)
                .stream().min(Comparator.comparingDouble(owner::distanceToSqr)).orElse(null);
    }

    public static InteractionResult useBed(ServerPlayer owner, InteractionHand hand, BlockPos pos) {
        if (!owner.isShiftKeyDown()
                || hand != InteractionHand.MAIN_HAND || !owner.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        var state = owner.level().getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) return InteractionResult.PASS;
        if (state.getValue(BedBlock.PART) == BedPart.FOOT) pos = pos.relative(state.getValue(BedBlock.FACING));
        var bed = GlobalPos.of(owner.level().dimension(), pos);
        if (!bed.equals(DeliveryDialog.ownerBed(owner))) return InteractionResult.PASS;
        var dog = nearbyDog(owner);
        return dog != null && dog.sendHome(owner, bed) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
