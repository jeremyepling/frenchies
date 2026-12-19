package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEquipment;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEvents;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

final class CuriosFrontpackGameTest {
    static void carry(GameTestHelper h) {
        var p = CompanionTravelTests.player(h, 5.5, 5.5);
        var dog = CompanionTravelTests.dog(h, p);
        var pack = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.FRONT_PACK.get()), "Body pack");
        var chestPack = CompanionWhistleTests.named(pack.copy(), "Chest pack");
        var armor = new ItemStack(Items.IRON_CHESTPLATE);
        var inventory = CuriosApi.getCuriosInventoryOrNull(p);
        h.assertTrue(inventory != null && CuriosApi.isStackValid(new SlotContext("body", p, 0, false, true), pack),
                "Curios Body rejected the front pack");
        p.setItemSlot(EquipmentSlot.CHEST, armor);
        inventory.setEquippedCurio("body", 0, pack);
        h.assertTrue(ItemStack.matches(FrontpackEquipment.wornBy(p), pack), "Accessory hidden by chest armor");
        FrenchieGameTests.packMovingDog(h, p, dog);
        p.setItemSlot(EquipmentSlot.CHEST, chestPack);
        h.assertTrue(ItemStack.matches(FrontpackEquipment.wornBy(p), chestPack), "Chest pack lost priority");
        p.setItemSlot(EquipmentSlot.CHEST, armor);
        FrontpackEvents.releaseWhenUnequipped(p);
        h.assertTrue(FrontpackAttachments.pack(p).hasCarriedFrenchie(), "Removing just the chest pack released the dog");
        inventory.setEquippedCurio("body", 0, ItemStack.EMPTY);
        FrontpackEvents.releaseWhenUnequipped(p);
        FrenchieGameTests.releasedDog(h, p, dog.getUUID());
        h.assertTrue(p.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "Release displaced armor");
        CompanionTravelTests.disconnect(p);
        h.succeed();
    }
}
