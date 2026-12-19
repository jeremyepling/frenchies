package net.j40climb.frenchies.common.entity.frenchie.owner;

import java.util.Optional;
import java.util.UUID;
import net.j40climb.frenchies.Frenchies;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record OwnerMenuPayload(UUID dog, Component name, Component status, int actions, Optional<UUID> route)
        implements CustomPacketPayload {
    public static final Type<OwnerMenuPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "owner_menu"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OwnerMenuPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, OwnerMenuPayload::dog, ComponentSerialization.STREAM_CODEC, OwnerMenuPayload::name,
            ComponentSerialization.STREAM_CODEC, OwnerMenuPayload::status, ByteBufCodecs.VAR_INT, OwnerMenuPayload::actions,
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs::optional), OwnerMenuPayload::route, OwnerMenuPayload::new);

    @Override public Type<OwnerMenuPayload> type() { return TYPE; }
}
