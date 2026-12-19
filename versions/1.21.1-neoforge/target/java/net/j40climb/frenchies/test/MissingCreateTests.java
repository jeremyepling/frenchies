package net.j40climb.frenchies.test;

import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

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
        var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var pickup = GlobalPos.of(h.getLevel().dimension(), dog.blockPosition().below());
        var destination = GlobalPos.of(h.getLevel().dimension(), dog.blockPosition().east());
        h.getLevel().setBlockAndUpdate(destination.pos(), Blocks.CHEST.defaultBlockState());
        data.put("LogisticsPickup", GlobalPos.CODEC.encodeStart(ops, pickup).getOrThrow());
        data.put("LogisticsDestination", GlobalPos.CODEC.encodeStart(ops, destination).getOrThrow());
        data.putInt("LogisticsSide", Direction.WEST.ordinal());
        data.put("LogisticsCargo", cargo.save(h.getLevel().registryAccess()));
        data.putBoolean("LogisticsPaused", false);
        var restored = CompanionTravelTests.reload(h, dog, data);
        var job = restored.logistics();
        h.assertTrue(pickup.equals(job.pickup()) && destination.equals(job.destination())
                        && restored.hasLogisticsAssignment() && job.paused() && !restored.isLogisticsWorking()
                        && !job.resume(owner) && !restored.isOrderedToSit() && ItemStack.matches(cargo, job.cargo()),
                "Removing Create resumed a route or stranded its cargo");
        int slot = owner.getInventory().getFreeSlot();
        h.assertTrue(OwnerMenu.respond(owner, restored.getUUID(), OwnerMenu.Action.CLEAR_ROUTE) == 1
                        && OwnerMenu.respond(owner, restored.getUUID(), OwnerMenu.Action.CLEAR_ROUTE) == 0
                        && !restored.hasLogisticsAssignment() && job.cargo().isEmpty() && restored.getMouthItem().isEmpty()
                        && ItemStack.matches(cargo, owner.getInventory().getItem(slot))
                        && owner.getInventory().countItem(Items.COPPER_INGOT) == cargo.getCount(),
                "Clearing an obsolete route did not return the original stack exactly once");
        h.succeed();
    }
}
