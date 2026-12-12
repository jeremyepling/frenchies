package net.j40climb.frenchies.common.entity.frenchie.logistics;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Wrench clicks are intercepted only after the owner explicitly starts a short configuration session. */
public final class LogisticsInteraction {
    private record Setup(UUID dog, Identifier dimension, BlockPos pickup, BlockPos delivery, Direction side, long until) {}
    private static final Map<UUID, Setup> SETUPS = new HashMap<>();
    private static final Identifier WRENCH = Identifier.fromNamespaceAndPath("create", "wrench");

    public static boolean wrench(ItemStack stack) {
        return LogisticsPlatform.available() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(WRENCH);
    }

    public static InteractionResult dog(Player player, InteractionHand hand, FrenchieEntity dog) {
        if (!wrench(player.getItemInHand(hand))) return InteractionResult.PASS;
        if (!dog.isOwnedBy(player)) return InteractionResult.FAIL;
        if (!(player instanceof ServerPlayer owner)) return InteractionResult.SUCCESS;
        var job = dog.logistics();
        var setup = SETUPS.get(owner.getUUID());
        if (setup != null && (setup.until < owner.level().getGameTime()
                || !setup.dimension.equals(owner.level().dimension().identifier()))) {
            SETUPS.remove(owner.getUUID());
            setup = null;
        }
        if (setup != null && setup.dog.equals(dog.getUUID()) && setup.pickup != null && setup.delivery != null) {
            if (job.assign(owner, setup.pickup, setup.delivery, setup.side)) {
                SETUPS.remove(owner.getUUID());
                message(owner, "started");
            } else message(owner, "unavailable");
        } else if (player.isShiftKeyDown()) {
            if (job.assigned()) {
                if (job.paused()) message(owner, job.resume(owner) ? "started" : "unavailable");
                else { job.pause(); message(owner, "paused"); }
            } else {
                SETUPS.put(owner.getUUID(), new Setup(dog.getUUID(), owner.level().dimension().identifier(),
                        null, null, Direction.UP, owner.level().getGameTime() + 1200));
                message(owner, "pickup");
            }
        } else if (job.assigned()) {
            message(owner, job.paused() ? "inspect_paused" : "inspect_active");
            //? if >=26.1 {
            owner.sendSystemMessage(Component.translatable("frenchie.frenchies.logistics.route",
                    job.pickup().pos().toShortString(), job.destination().pos().toShortString())
                    .append(" ").append(Component.translatable("frenchie.frenchies.logistics.clear")
                            .withStyle(style -> style.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand(
                                    "/frenchie logistics clear " + dog.getUUID())))));
            //?}
        } else message(owner, "configure");
        return InteractionResult.SUCCESS;
    }

    public static boolean block(ServerPlayer owner, BlockPos pos, Direction side) {
        //? if >=26.1 {
        var setup = SETUPS.get(owner.getUUID());
        if (setup == null) return false;
        if (setup.until < owner.level().getGameTime()
                || !setup.dimension.equals(owner.level().dimension().identifier())) {
            SETUPS.remove(owner.getUUID());
            return false;
        }
        if (!(owner.level().getEntity(setup.dog) instanceof FrenchieEntity dog) || !dog.isOwnedBy(owner)) {
            SETUPS.remove(owner.getUUID());
            return false;
        }
        if (setup.pickup == null) {
            SETUPS.put(owner.getUUID(), new Setup(setup.dog, setup.dimension, pos.immutable(), null, side, setup.until));
            message(owner, "delivery");
        } else if (!setup.pickup.closerThan(pos, LogisticsGoal.MAX_DISTANCE + .01)) {
            message(owner, "too_far");
        } else if (!LogisticsPlatform.destination(owner.level(), pos, side)) {
            message(owner, "invalid_destination");
        } else {
            SETUPS.put(owner.getUUID(), new Setup(setup.dog, setup.dimension, setup.pickup, pos.immutable(), side, setup.until));
            message(owner, "confirm");
        }
        return true;
        //?} else {
        /*return false;
        *///?}
    }

    public static void forget(ServerPlayer player) { SETUPS.remove(player.getUUID()); }
    public static void register(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> dispatcher) {
        //? if >=26.1 {
        dispatcher.register(net.minecraft.commands.Commands.literal("frenchie")
                .then(net.minecraft.commands.Commands.literal("logistics")
                        .then(net.minecraft.commands.Commands.literal("clear")
                                .then(net.minecraft.commands.Commands.argument("dog", net.minecraft.commands.arguments.UuidArgument.uuid())
                                        .executes(context -> {
                                            var owner = context.getSource().getPlayerOrException();
                                            var id = net.minecraft.commands.arguments.UuidArgument.getUuid(context, "dog");
                                            if (!(owner.level().getEntity(id) instanceof FrenchieEntity dog)
                                                    || owner.distanceToSqr(dog) > 64 || !dog.isOwnedBy(owner)) return 0;
                                            boolean cleared = dog.logistics().clear(owner);
                                            message(owner, cleared ? "cleared" :
                                                    dog.logistics().hasUnresolvedCargo() ? "unavailable" : "inventory_full");
                                            SETUPS.remove(owner.getUUID());
                                            return cleared ? 1 : 0;
                                        })))));
        //?}
    }
    private static void message(ServerPlayer owner, String key) {
        CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.logistics." + key));
    }
}
