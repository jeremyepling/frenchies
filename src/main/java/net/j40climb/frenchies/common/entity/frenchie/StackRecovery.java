package net.j40climb.frenchies.common.entity.frenchie;

import com.mojang.serialization.Codec;
import net.j40climb.frenchies.Frenchies;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Raw stacks outlive their dog and remain claimable across dimensions and server restarts. */
public final class StackRecovery extends SavedData {
    static final SavedDataType<StackRecovery> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "recovery"), () -> new StackRecovery(Map.of()),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, CompoundTag.CODEC.listOf()).fieldOf("items").codec()
                    .xmap(StackRecovery::new, data -> data.items), null);

    private final Map<UUID, List<CompoundTag>> items = new HashMap<>();

    private StackRecovery(Map<UUID, List<CompoundTag>> saved) {
        saved.forEach((owner, stacks) -> items.put(owner, new ArrayList<>(stacks)));
    }

    //? if <26.1 {
    /*@Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        return TYPE.write(this, tag, registries);
    }
    *///?}

    static StackRecovery get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    void keep(UUID owner, CompoundTag raw) {
        items.computeIfAbsent(owner, ignored -> new ArrayList<>()).add(raw);
        setDirty();
    }

    public static int recover(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return 0;
        var data = get(player.level().getServer());
        var pending = data.items.get(player.getUUID());
        if (pending == null) {
            player.sendSystemMessage(Component.translatable("frenchie.frenchies.recovery.empty"));
            return 0;
        }
        int recovered = 0;
        var inventory = player.getInventory();
        for (var iterator = pending.iterator(); iterator.hasNext();) {
            int slot = inventory.getFreeSlot();
            if (slot < 0) break;
            var stack = SavedStack.decode(iterator.next(), player.registryAccess());
            if (stack.isEmpty()) continue;
            inventory.setItem(slot, stack);
            iterator.remove();
            data.setDirty();
            recovered++;
        }
        if (pending.isEmpty()) data.items.remove(player.getUUID());
        player.sendSystemMessage(Component.translatable("frenchie.frenchies.recovery.result", recovered, pending.size()));
        if (!pending.isEmpty()) {
            player.sendSystemMessage(Component.translatable("frenchie.frenchies.recovery.retry"));
        }
        return recovered;
    }
}
