package net.j40climb.frenchies.mixin;

import java.util.UUID;
import net.minecraft.world.entity.Entity;
//? if >=26.1 {
import net.minecraft.world.entity.EntityReference;
//?}
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Vanilla keeps these pickup restrictions even while the referenced player is offline. */
@Mixin(ItemEntity.class)
public interface LooseItemAccess {
    @Accessor("thrower")
    //? if >=26.1 {
    @Nullable EntityReference<Entity> frenchies$thrower();
    //?} else {
    /*@Nullable UUID frenchies$thrower();
    *///?}

    @Accessor("target")
    @Nullable UUID frenchies$pickupTarget();
}
