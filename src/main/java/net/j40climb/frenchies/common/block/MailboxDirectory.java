package net.j40climb.frenchies.common.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.j40climb.frenchies.Frenchies;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class MailboxDirectory extends SavedData {
    public record Address(UUID owner, String name, GlobalPos location, UUID id) {
        public static final Codec<Address> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Address::owner),
                Codec.STRING.fieldOf("name").forGetter(Address::name),
                GlobalPos.CODEC.fieldOf("location").forGetter(Address::location),
                UUIDUtil.CODEC.fieldOf("id").forGetter(Address::id)
        ).apply(i, Address::new));
    }

    private static final SavedDataType<MailboxDirectory> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "mailboxes"), () -> new MailboxDirectory(List.of()),
            Address.CODEC.listOf().fieldOf("addresses").codec().xmap(MailboxDirectory::new, MailboxDirectory::addresses), null);
    private final Map<UUID, Address> byOwner = new HashMap<>();

    private MailboxDirectory(List<Address> saved) {
        for (Address address : saved) byOwner.put(address.owner(), address);
    }

    public static MailboxDirectory get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public static void joined(ServerPlayer player) {
        get(player.level().getServer()).refreshName(player.getUUID(), player.getName().getString());
    }

    public void refreshName(UUID owner, String name) {
        // A profile name may be reused while the previous owner is offline.
        byOwner.replaceAll((id, address) -> {
            String label = id.equals(owner) ? name
                    : address.name().equalsIgnoreCase(name) ? id.toString() : address.name();
            if (label.equals(address.name())) return address;
            setDirty();
            return new Address(id, label, address.location(), address.id());
        });
    }

    public Optional<Address> find(UUID owner) {
        return Optional.ofNullable(byOwner.get(owner));
    }

    public Optional<Address> find(String name) {
        return addresses().stream().filter(address -> address.name().equalsIgnoreCase(name)).findFirst();
    }

    public List<Address> addresses() {
        return byOwner.values().stream().sorted(Comparator.comparing(Address::name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Address::owner)).toList();
    }

    void register(Address address) {
        byOwner.put(address.owner(), address);
        setDirty();
    }

    void remove(UUID owner, UUID id, GlobalPos location) {
        var current = byOwner.get(owner);
        if (current != null && current.id().equals(id) && current.location().equals(location)) {
            byOwner.remove(owner);
            setDirty();
        }
    }

    public Optional<MailboxBlockEntity> resolve(MinecraftServer server, Address address) {
        // Confirmed parcels follow the same physical mailbox even after a profile rename.
        var current = byOwner.get(address.owner());
        if (current == null || !current.id().equals(address.id()) || !current.location().equals(address.location())) {
            return Optional.empty();
        }
        var level = server.getLevel(address.location().dimension());
        var pos = address.location().pos();
        if (level != null && level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof MailboxBlockEntity box
                && address.id().equals(box.id()) && address.owner().equals(box.owner())) return Optional.of(box);
        return Optional.empty();
    }

    //? if <26.1 {
    /*@Override
    public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        return TYPE.write(this, tag, registries);
    }
    *///?}
}
