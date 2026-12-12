//? if <26.1 {
/*package net.j40climb.frenchies.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class LegacyGameTestHelper extends GameTestHelper {
    private final List<UUID> players = new ArrayList<>();

    LegacyGameTestHelper(GameTestHelper helper) {
        super(helper.testInfo);
        testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { disconnect(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { disconnect(); }
        });
    }

    // 1.21.1 places the first template layer one block above the helper's structure block.
    @Override public BlockPos absolutePos(BlockPos pos) { return super.absolutePos(pos).above(); }
    @Override public Vec3 absoluteVec(Vec3 vec) { return super.absoluteVec(vec).add(0, 1, 0); }
    @Override public BlockPos relativePos(BlockPos pos) {
        return pos.subtract(absolutePos(BlockPos.ZERO));
    }
    @Override public Vec3 relativeVec(Vec3 vec) { return super.relativeVec(vec).subtract(0, 1, 0); }

    @Override public ServerPlayer makeMockServerPlayerInLevel() { return makeMockPlayer(GameType.SURVIVAL); }

    @Override public ServerPlayer makeMockPlayer(GameType mode) {
        var id = UUID.randomUUID();
        var profile = new GameProfile(id, "dog-" + id.toString().substring(0, 8));
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var level = getLevel();
        var server = level.getServer();
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        GameTestPlayers.configureConnection(connection);
        var player = new ServerPlayer(server, level, profile, cookie.clientInformation()) {};
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(mode);
        player.moveTo(absoluteVec(new Vec3(1.5, 1, 1.5)), 0, 0);
        players.add(id);
        return player;
    }

    private void disconnect() {
        var list = getLevel().getServer().getPlayerList();
        for (var id : players) {
            var player = list.getPlayer(id);
            if (player != null) list.remove(player);
        }
    }
}
*///?}
