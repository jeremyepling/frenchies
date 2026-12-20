package net.j40climb.frenchies.common.entity.frenchie.logistics;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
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
        var setup = setupFor(owner);
        if (setup != null && setup.dog.equals(dog.getUUID()) && setup.pickup != null && setup.delivery != null) {
            if (job.assign(owner, setup.pickup, setup.delivery, setup.side)) {
                forget(owner);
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
            if (job.hasUnresolvedCargo()) {
                message(owner, "missing_provider");
                return InteractionResult.SUCCESS;
            }
            var clear = Component.translatable("frenchie.frenchies.logistics.clear")
                    .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand(
                            "/" + clearCommand(dog))));
            if (job.pickup() == null || job.destination() == null) {
                owner.sendSystemMessage(clear);
            } else {
                message(owner, job.paused() ? "inspect_paused" : "inspect_active");
                owner.sendSystemMessage(Component.translatable("frenchie.frenchies.logistics.route",
                        job.pickup().pos().toShortString(), job.destination().pos().toShortString())
                        .append(" ").append(clear));
            }
        } else message(owner, "configure");
        return InteractionResult.SUCCESS;
    }

    public static boolean block(ServerPlayer owner, BlockPos pos, Direction side) {
        var setup = setupFor(owner);
        if (setup == null || side == null) return false;
        if (!(owner.level().getEntity(setup.dog) instanceof FrenchieEntity dog) || !dog.isOwnedBy(owner)) {
            forget(owner);
            return false;
        }
        if (setup.pickup == null) {
            SETUPS.put(owner.getUUID(), new Setup(setup.dog, setup.dimension, pos.immutable(), null, side, setup.until));
            message(owner, "delivery");
        } else if (!setup.pickup.closerThan(pos, LogisticsGoal.MAX_DISTANCE + .01)
                || !LogisticsPlatform.destination(owner.level(), pos, side)) {
            // An attempted replacement cancels the previous destination, even when rejected.
            SETUPS.put(owner.getUUID(), new Setup(setup.dog, setup.dimension, setup.pickup, null, side, setup.until));
            message(owner, setup.pickup.closerThan(pos, LogisticsGoal.MAX_DISTANCE + .01)
                    ? "invalid_destination" : "too_far");
        } else {
            SETUPS.put(owner.getUUID(), new Setup(setup.dog, setup.dimension, setup.pickup, pos.immutable(), side, setup.until));
            message(owner, "confirm");
        }
        return true;
    }

    private static Setup setupFor(ServerPlayer owner) {
        var setup = SETUPS.get(owner.getUUID());
        if (setup != null && (setup.until < owner.level().getGameTime()
                || !setup.dimension.equals(owner.level().dimension().identifier()))) {
            forget(owner);
            return null;
        }
        return setup;
    }

    public static void forget(ServerPlayer player) { SETUPS.remove(player.getUUID()); }

    public static String clearCommand(FrenchieEntity dog) {
        if (!LogisticsPlatform.available()) {
            return "frenchie owner " + dog.getUUID() + " recover " + dog.logistics().clearToken();
        }
        return "frenchie logistics clear " + dog.getUUID() + " " + dog.logistics().clearToken();
    }

    public static void register(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
        if (!LogisticsPlatform.available()) return;
        dispatcher.register(Commands.literal("frenchie")
                .then(Commands.literal("logistics").then(Commands.literal("clear")
                        .then(Commands.argument("dog", UuidArgument.uuid())
                                .then(Commands.argument("route", UuidArgument.uuid())
                                        .executes(context -> clear(context.getSource().getPlayerOrException(),
                                                UuidArgument.getUuid(context, "dog"), UuidArgument.getUuid(context, "route"))))))));
    }

    private static int clear(ServerPlayer owner, UUID id, UUID token) {
        if (!(owner.level().getEntity(id) instanceof FrenchieEntity dog) || !dog.isOwnedBy(owner)
                || !owner.isAlive() || owner.isSpectator() || !dog.isAlive() || owner.distanceToSqr(dog) > 64) return 0;
        var job = dog.logistics();
        if (!job.acceptsClear(token)) {
            message(owner, "unavailable");
            return 0;
        }
        boolean cleared = job.clear(owner);
        message(owner, cleared ? "cleared" : job.hasUnresolvedCargo() ? "missing_provider" : "inventory_full");
        return cleared ? 1 : 0;
    }

    private static void message(ServerPlayer owner, String key) {
        CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.logistics." + key));
    }
}
