package net.j40climb.frenchies.common.entity.frenchie.frontpack;

import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

final class LegacyTrinkets {
    static ItemStack find(LivingEntity entity) {
        return TrinketsApi.getTrinketComponent(entity)
                .flatMap(component -> component.getEquipped(stack -> stack.is(FrontpackEquipment.PACKS)).stream().findFirst())
                .map(entry -> entry.getB()).orElse(ItemStack.EMPTY);
    }
}
