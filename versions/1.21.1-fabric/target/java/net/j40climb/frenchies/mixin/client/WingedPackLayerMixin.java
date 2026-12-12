package net.j40climb.frenchies.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ElytraLayer.class)
abstract class WingedPackLayerMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean frenchies$wingedPack(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || (item == Items.ELYTRA && stack.is(FrenchieRegistry.WINGED_FRONT_PACK.get()));
    }
}
