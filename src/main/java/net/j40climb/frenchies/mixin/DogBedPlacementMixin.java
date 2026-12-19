package net.j40climb.frenchies.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.j40climb.frenchies.common.item.DogBedItem;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemStack.class)
abstract class DogBedPlacementMixin {
    @WrapMethod(method = "useOn")
    private InteractionResult frenchies$placeBed(UseOnContext context, Operation<InteractionResult> original) {
        if (context.getItemInHand().getItem() instanceof DogBedItem) {
            return DogBedItem.placeInvitation(context, () -> original.call(context));
        }
        return original.call(context);
    }
}
