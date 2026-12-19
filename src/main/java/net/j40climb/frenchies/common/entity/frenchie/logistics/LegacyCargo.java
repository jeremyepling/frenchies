package net.j40climb.frenchies.common.entity.frenchie.logistics;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.SavedStack;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** An older world may still have cargo in transit. Keep the stack until its owner
 * clears the route or the dog drops it on death. Never resume an obsolete route. */
public final class LegacyCargo {
    private final FrenchieEntity dog;
    private final SavedStack cargo = new SavedStack("LogisticsCargo");
    private GlobalPos pickup, destination;
    private int side;

    public LegacyCargo(FrenchieEntity dog) { this.dog = dog; }

    public boolean assigned() { return cargo.occupied() || pickup != null && destination != null; }
    public boolean paused() { return true; }
    public boolean resume(ServerPlayer owner) { return false; }
    public ItemStack cargo() { return cargo.get(); }
    public boolean hasUnresolvedCargo() { return cargo.unresolved(); }

    /** Clear only after the owner has room for the complete original stack. */
    public boolean clear(ServerPlayer owner) {
        if (!dog.isOwnedBy(owner) || cargo.unresolved()) return false;
        if (!cargo().isEmpty()) {
            int slot = owner.getInventory().getFreeSlot();
            if (slot < 0) return false;
            owner.getInventory().setItem(slot, cargo());
            cargo.set(ItemStack.EMPTY);
        }
        pickup = destination = null;
        sync();
        return true;
    }

    private void sync() { dog.syncLogistics(assigned(), false, cargo()); }

    public void save(ValueOutput output) {
        if (!assigned()) return;
        if (pickup != null) output.store("LogisticsPickup", GlobalPos.CODEC, pickup);
        if (destination != null) output.store("LogisticsDestination", GlobalPos.CODEC, destination);
        output.putBoolean("LogisticsPaused", true);
        output.putInt("LogisticsSide", side);
        cargo.save(output);
    }

    public void load(ValueInput input) {
        pickup = input.read("LogisticsPickup", GlobalPos.CODEC).orElse(null);
        destination = input.read("LogisticsDestination", GlobalPos.CODEC).orElse(null);
        side = input.getIntOr("LogisticsSide", Direction.UP.ordinal());
        cargo.load(input, dog.registryAccess());
        sync();
    }

    public void dropOnDeath(ServerLevel level) {
        if (cargo().isEmpty()) return;
        //? if >=26.1 {
        dog.spawnAtLocation(level, cargo());
        //?} else {
        /*dog.spawnAtLocation(cargo());
        *///?}
        cargo.set(ItemStack.EMPTY);
        sync();
    }
}
