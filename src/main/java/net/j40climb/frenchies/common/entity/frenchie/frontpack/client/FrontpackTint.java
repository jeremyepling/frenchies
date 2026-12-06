package net.j40climb.frenchies.common.entity.frenchie.frontpack.client;

import com.mojang.serialization.MapCodec;
//? if >=26.1 {
import net.minecraft.client.color.item.ItemTintSource;
//?}
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
//? if >=26.1 {
import net.minecraft.util.ARGB;
//?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

//? if >=26.1 {
enum FrontpackTint implements ItemTintSource {
//?} else {
/*enum FrontpackTint {
*///?}
    INSTANCE;

    static final MapCodec<FrontpackTint> CODEC = MapCodec.unit(INSTANCE);

    static @Nullable Integer dyedFabric(ItemStack stack) {
        var dye = stack.get(DataComponents.DYED_COLOR);
        if (dye == null) return null;
        //? if >=26.1 {
        int color = ARGB.opaque(dye.rgb());
        return ARGB.srgbLerp(0.25F, color, ARGB.greyscale(color));
        //?} else {
        /*int rgb = dye.rgb();
        int red = rgb >> 16 & 255, green = rgb >> 8 & 255, blue = rgb & 255;
        int grey = (int)(0.3F * red + 0.59F * green + 0.11F * blue);
        return 0xff000000 | (3 * red + grey) / 4 << 16 | (3 * green + grey) / 4 << 8 | (3 * blue + grey) / 4;
        *///?}
    }

    //? if >=26.1 {
    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        Integer tint = dyedFabric(stack);
        return tint == null ? 0xFF393939 : tint;
    }

    @Override
    public MapCodec<FrontpackTint> type() {
        return CODEC;
    }
    //?}
}
