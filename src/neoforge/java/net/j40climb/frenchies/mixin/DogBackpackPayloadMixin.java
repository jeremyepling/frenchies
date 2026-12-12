package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpackIntegration;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.handling.MainThreadPayloadHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MainThreadPayloadHandler.class, remap = false)
abstract class DogBackpackPayloadMixin<T extends CustomPacketPayload> {
    @Shadow @Final private IPayloadHandler<T> handler;

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void frenchies$validateProviderPayload(T payload, IPayloadContext context, CallbackInfo callback) {
        if (context.protocol() != ConnectionProtocol.PLAY || context.flow() != PacketFlow.SERVERBOUND
                || !DogBackpackIntegration.isProviderPayload(payload)) return;

        // Some provider menu buttons go straight to custom handlers without vanilla's stillValid check.
        callback.cancel();
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && DogBackpackIntegration.shouldHandle(payload, player)) {
                handler.handle(payload, context);
            }
        });
    }
}
