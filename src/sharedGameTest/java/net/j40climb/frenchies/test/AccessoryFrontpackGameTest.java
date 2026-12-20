package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEquipment;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class AccessoryFrontpackGameTest {
    static void carry(GameTestHelper h, AccessorySlots.Slot slot) {
        carry(h, slot, null);
    }

    static void carry(GameTestHelper h, AccessorySlots.Slot slot, AccessorySlots.Slot preferredSlot) {
        var p = CompanionTravelTests.player(h, 5.5, 5.5);
        var dog = CompanionTravelTests.dog(h, p);
        var pack = CompanionWhistleTests.named(new ItemStack(FrenchieRegistry.FRONT_PACK.get()), "Accessory pack");
        var chestPack = CompanionWhistleTests.named(pack.copy(), "Chest pack");
        var armor = new ItemStack(Items.IRON_CHESTPLATE);
        p.setItemSlot(EquipmentSlot.CHEST, armor);
        slot.set(p, pack);
        h.assertTrue(ItemStack.matches(FrontpackEquipment.wornBy(p), pack), "Accessory hidden by chest armor");
        if (preferredSlot != null) {
            var preferredPack = CompanionWhistleTests.named(pack.copy(), "Curios pack");
            preferredSlot.set(p, preferredPack);
            h.assertTrue(ItemStack.matches(FrontpackEquipment.wornBy(p), preferredPack), "Curios lost priority over Baubles");
        }
        FrenchieGameTests.packMovingDog(h, p, dog);
        p.setItemSlot(EquipmentSlot.CHEST, chestPack);
        h.assertTrue(ItemStack.matches(FrontpackEquipment.wornBy(p), chestPack), "Chest pack lost priority");
        p.setItemSlot(EquipmentSlot.CHEST, armor);
        h.startSequence().thenExecuteAfter(3, () -> {
            h.assertTrue(FrontpackAttachments.pack(p).hasCarriedFrenchie(), "Removing just the chest pack released the dog");
            // The embedded connection lacks the network loop that drives the NeoForge player tick.
            p.doTick();
            if (preferredSlot != null) {
                preferredSlot.set(p, ItemStack.EMPTY);
                p.doTick();
                h.assertTrue(preferredSlot.get(p).isEmpty() && ItemStack.matches(FrontpackEquipment.wornBy(p), pack)
                                && FrontpackAttachments.pack(p).hasCarriedFrenchie(),
                        "Removing the Curios pack did not fall back to the original Baubles pack");
            }
            slot.set(p, ItemStack.EMPTY);
            h.assertTrue(slot.get(p).isEmpty() && FrontpackEquipment.wornBy(p).isEmpty(), "Accessory stayed equipped");
            p.doTick();
        }).thenWaitUntil(() -> {
            var restored = h.getLevel().getEntity(dog.getUUID());
            h.assertTrue(restored instanceof net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity pet
                            && pet.isOwnedBy(p) && !FrontpackAttachments.pack(p).hasCarriedFrenchie(),
                    "The normal equipment tick did not return the original dog");
        }).thenExecute(() -> {
            h.assertTrue(p.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "Release displaced armor");
            CompanionTravelTests.disconnect(p);
        }).thenSucceed();
    }
}
