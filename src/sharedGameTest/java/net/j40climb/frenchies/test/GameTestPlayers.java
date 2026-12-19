package net.j40climb.frenchies.test;

import io.netty.channel.embedded.EmbeddedChannel;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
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
//? if >=26.1 {
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
//?}
import net.minecraft.world.phys.EntityHitResult;
*///?}

public final class GameTestPlayers {
    public static ServerPlayer connect(GameTestHelper helper) {
        //? if neoforge && >=26.1 {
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

    static void configureConnection(net.minecraft.network.Connection connection) {
        //? if neoforge {
        NetworkRegistry.configureMockConnection(connection);
        //?} else if <26.1 {
        /*// Embedded clients skip login negotiation. Cardinal Components disconnects them
        // before the first player tick unless they declare their entity sync channel.
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cardinal-components-entity")) {
            ((net.fabricmc.fabric.impl.networking.ChannelInfoHolder) connection)
                    .fabric_getPendingChannelsNames(net.minecraft.network.ConnectionProtocol.PLAY)
                    .add(net.minecraft.resources.ResourceLocation.parse("cardinal-components:entity_sync"));
        }
        *///?}
    }

    static void join(GameTestHelper helper, ServerPlayer player, CommonListenerCookie cookie) {
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        // Configure the embedded channel before any login-event payload can be sent.
        configureConnection(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        configure(player);
    }

    public static void configure(ServerPlayer player) {
        //? if neoforge {
        configureConnection(player.connection.getConnection());
        //?} else if >=26.1 {
        /*player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        *///?}
    }

    /** Seed only the celebration lottery; exercise the real fetch handoff and verify exact toy custody. */
    public static void returnBallForTrick(GameTestHelper h, ServerPlayer owner,
                                          FrenchieEntity dog) {
        var ball = new ItemStack(FrenchieRegistry.SQUEAKY_TOY.get());
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        dog.setItemSlot(EquipmentSlot.OFFHAND, ball.copy());
        dog.getRandom().setSeed(4096L);
        interact(owner, dog, InteractionHand.MAIN_HAND);
        h.assertTrue(ItemStack.matches(owner.getMainHandItem(), ball) && dog.getOffhandItem().isEmpty(),
                "Returning the fetched ball failed to transfer it exactly once");
    }

    public static InteractionResult interact(ServerPlayer player, Entity entity, InteractionHand hand) {
        // Fabric invokes this event in the server packet listener, before Player.interactOn.
        //? if fabric {
        /*var result = UseEntityCallback.EVENT.invoker().interact(player, player.level(), hand, entity, new EntityHitResult(entity));
        if (result != InteractionResult.PASS) return result;
        *///?}
        return player.interactOn(entity, hand, Vec3.ZERO);
    }
}
