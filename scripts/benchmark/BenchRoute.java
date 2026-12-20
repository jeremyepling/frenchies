package bench;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.UUID;

/** Two stationary server players. Suppress outbound packets identically in both arms. */
final class BenchRoute {
    private final ServerPlayer owner;
    private final ServerPlayer recipient;
    private final UUID dogId;
    private ItemStack expected;
    private int sent;
    private boolean accepted;
    int completed;

    BenchRoute(ServerLevel level, boolean courier) {
        owner = connect(level, 1, 0.5);
        recipient = connect(level, 2, 16.5);
        if (courier) {
            var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("frenchies:frenchie"));
            var dog = (FrenchieEntity) type.spawn(level, new BlockPos(1, 80, 8), EntitySpawnReason.COMMAND);
            dog.tame(owner);
            dog.sitDown();
            dogId = dog.getUUID();
        } else dogId = null;
    }

    private static ServerPlayer connect(ServerLevel level, int id, double x) {
        var server = level.getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(new UUID(0, id), "Bench" + id), false);
        var player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override public void send(Packet<?> packet) {}
            @Override public void send(Packet<?> packet, ChannelFutureListener listener) {}
            @Override public void send(Packet<?> packet, ChannelFutureListener listener, boolean flush) {}
            @Override public InetSocketAddress getRemoteAddress() { return new InetSocketAddress("127.0.0.1", 0); }
            @Override public boolean isMemoryConnection() { return true; }
        };
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(x, 80, 8.5, 0, 0);
        player.getInventory().clearContent();
        return player;
    }

    private static void click(ServerPlayer player, FrenchieEntity dog) {
        var hand = InteractionHand.MAIN_HAND;
        var result = UseEntityCallback.EVENT.invoker().interact(player, player.level(), hand, dog, new EntityHitResult(dog));
        if (result == InteractionResult.PASS) player.interactOn(dog, hand, Vec3.ZERO);
    }

    boolean tick(ServerLevel level, boolean dispatch) {
        if (!owner.isAlive() || !recipient.isAlive()) throw new IllegalStateException("Lost a player");
        if (dogId == null) return true;
        if (!(level.getEntity(dogId) instanceof FrenchieEntity dog)) return false;
        if (!dog.isAlive()) throw new IllegalStateException("Courier died");
        if (accepted && !dog.isDelivering()) {
            if (!dog.isOwnedBy(owner) || dog.distanceToSqr(owner) > 36 || dog.delivery().hasParcel()
                    || owner.getInventory().countItem(Items.BUNDLE) != 0
                    || recipient.getInventory().countItem(Items.BUNDLE) != 1
                    || !ItemStack.matches(expected, recipient.getMainHandItem())) {
                throw new IllegalStateException("Invalid courier return or receipt");
            }
            completed++;
            accepted = false;
            recipient.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        if (sent == completed) {
            if (!dispatch) return true;
            expected = new ItemStack(Items.BUNDLE);
            expected.set(DataComponents.CUSTOM_NAME, Component.literal("Parcel " + ++sent));
            expected.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStackTemplate(Items.AMETHYST_SHARD, 7))));
            owner.setItemInHand(InteractionHand.MAIN_HAND, expected.copy());
            click(owner, dog);
            for (String verb : List.of("choose", "send")) {
                level.getServer().getCommands().performPrefixedCommand(owner.createCommandSourceStack(),
                        "frenchiedelivery " + dogId + " " + verb + " " + recipient.getStringUUID());
            }
            if (!dog.isDelivering() || !owner.getMainHandItem().isEmpty() || !ItemStack.matches(expected, dog.getParcel())) {
                throw new IllegalStateException("Dispatch failed for parcel " + sent);
            }
        } else if (!accepted && recipient.getUUID().equals(dog.delivery().waitingRecipient())) {
            click(recipient, dog);
            if (!ItemStack.matches(expected, recipient.getMainHandItem())) throw new IllegalStateException("Acceptance failed");
            accepted = true;
        }
        return false;
    }
}
