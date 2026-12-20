package net.j40climb.frenchies.common.entity.frenchie.frontpack;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import tld.unknown.baubles.Registries;
import tld.unknown.baubles.api.BaubleType;

final class BaublesFrontpack {
    static ItemStack findEquipped(Player wearer) {
        var stack = wearer.getData(Registries.ATTACHMENT_BAUBLES).getBaubleInSlot(BaubleType.BODY);
        return stack.is(FrontpackEquipment.PACKS) ? stack : ItemStack.EMPTY;
    }
}
