package net.j40climb.frenchies.common.entity.frenchie.frontpack;

import net.j40climb.frenchies.Frenchies;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class FrontpackEquipment {
    private FrontpackEquipment() {}

    public static final TagKey<Item> PACKS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "front_packs"));

    public static Component releaseHint() {
        return Component.translatable("frenchie.frenchies.frontpack.release_hint",
                Component.keybind("key.sneak"), Component.keybind("key.use"));
    }

    public static ItemStack wornBy(LivingEntity wearer) {
        var chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(PACKS)) return chest;
        return FrontpackAccessorySlots.findEquipped(wearer);
    }
}
