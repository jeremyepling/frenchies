package net.j40climb.frenchies.common.entity.frenchie.frontpack.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

public final class AvatarRenderState {
    final AbstractClientPlayer player;
    final float bodyRot, ageInTicks;
    final int id;
    final boolean isInvisible, isFallFlying;
    FrontpackAppearance appearance;

    public AvatarRenderState(AbstractClientPlayer player, float partialTick) {
        this.player = player;
        this.bodyRot = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        this.ageInTicks = player.tickCount + partialTick;
        this.id = player.getId();
        this.isInvisible = player.isInvisible();
        this.isFallFlying = player.isFallFlying();
        FrontpackAppearance.extract(player, this);
    }

    float fallFlyingScale() {
        float ticks = player.getFallFlyingTicks() + ageInTicks - player.tickCount;
        return Mth.clamp(ticks * ticks / 100F, 0F, 1F);
    }
}
