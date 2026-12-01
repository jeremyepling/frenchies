package net.j40climb.frenchies.test;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
//? if neoforge {
import com.mojang.authlib.GameProfile;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.UUID;
//?} else {
/*import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.world.phys.EntityHitResult;
*///?}

public final class GameTestPlayers {
    public static ServerPlayer connect(GameTestHelper helper) {
        //? if neoforge {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-mock-player"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {
            @Override
            public GameType gameMode() {
                return GameType.CREATIVE;
            }
        };
        join(helper, player, cookie);
        //?} else {
        /*var player = helper.makeMockServerPlayerInLevel();
        configure(player);
        *///?}
        return player;
    }

    static void join(GameTestHelper helper, ServerPlayer player, CommonListenerCookie cookie) {
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        //? if neoforge {
        // Optional mods can send their first play payload during the login event.
        NetworkRegistry.configureMockConnection(connection);
        //?}
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        //? if fabric {
        /*configure(player);
        *///?}
    }

    public static void configure(ServerPlayer player) {
        //? if neoforge {
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        //?} else {
        /*player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        *///?}
    }

    static InteractionResult interact(ServerPlayer player, Entity entity, InteractionHand hand) {
        // Fabric invokes this event in the server packet listener, before Player.interactOn.
        //? if fabric {
        /*var result = UseEntityCallback.EVENT.invoker().interact(player, player.level(), hand, entity, new EntityHitResult(entity));
        if (result != InteractionResult.PASS) return result;
        *///?}
        return player.interactOn(entity, hand, Vec3.ZERO);
    }
}
