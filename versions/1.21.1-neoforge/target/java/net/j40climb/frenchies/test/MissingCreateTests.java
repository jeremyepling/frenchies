package net.j40climb.frenchies.test;

import net.j40climb.frenchies.Frenchies;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Keep this fixture loadable without any Create classes on the runtime classpath. */
final class MissingCreateTests {
    static void recoverCargo(GameTestHelper h) {
        var wheel = ResourceLocation.fromNamespaceAndPath(Frenchies.MOD_ID, "exercise_wheel");
        h.assertTrue(!BuiltInRegistries.BLOCK.containsKey(wheel) && !BuiltInRegistries.ITEM.containsKey(wheel)
                        && !BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(wheel),
                "Wheel registered without Create");
        var owner = CompanionTravelTests.player(h, 4.5, 2.5);
        var dog = CompanionTravelTests.dog(h, owner);
        var cargo = CompanionWhistleTests.named(new ItemStack(Items.COPPER_INGOT, 7), "Retired cargo");
        var data = dog.saveWithoutId(new CompoundTag());
        data.put("LogisticsCargo", cargo.save(h.getLevel().registryAccess()));
        data.putBoolean("LogisticsPaused", false);
        dog.load(data);
        h.assertTrue(dog.hasLogisticsAssignment() && !dog.isLogisticsWorking() && !dog.logistics().resume(owner)
                        && ItemStack.matches(cargo, dog.logistics().cargo()),
                "Removing Create resumed a route or stranded its cargo");
        int slot = owner.getInventory().getFreeSlot();
        h.assertTrue(dog.logistics().clear(owner) && !dog.hasLogisticsAssignment() && dog.logistics().cargo().isEmpty()
                        && ItemStack.matches(cargo, owner.getInventory().getItem(slot))
                        && owner.getInventory().countItem(Items.COPPER_INGOT) == cargo.getCount(),
                "Clearing an obsolete route did not return the original stack exactly once");
        h.succeed();
    }
}
