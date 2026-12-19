package net.j40climb.frenchies.common.entity.frenchie.logistics;

import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Allow owners to recover cargo from older saves. */
public final class LogisticsInteraction {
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
                                            return cleared ? 1 : 0;
                                        })))));
        //?}
    }
    private static void message(ServerPlayer owner, String key) {
        CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.logistics." + key));
    }
}
