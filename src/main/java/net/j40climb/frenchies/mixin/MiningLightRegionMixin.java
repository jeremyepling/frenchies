package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.client.MiningLight;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

//? if >=26.1 {
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;

@Mixin(RenderSectionRegion.class)
abstract class MiningLightRegionMixin implements BlockAndTintGetter {
    @Shadow @Final private ClientLevel level;
//?} else {
/*import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;

@Mixin(RenderChunkRegion.class)
abstract class MiningLightRegionMixin implements BlockAndTintGetter {
    @Shadow @Final protected Level level;
*///?}

    @Override
    public int getBrightness(LightLayer layer, BlockPos sample) {
        int vanilla = BlockAndTintGetter.super.getBrightness(layer, sample);
        if (layer == LightLayer.BLOCK && level instanceof MiningLight.View view) {
            return view.frenchies$miningLight().brightness(sample, vanilla);
        }
        return vanilla;
    }
}
