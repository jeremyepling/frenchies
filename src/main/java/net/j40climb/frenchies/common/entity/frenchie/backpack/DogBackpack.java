package net.j40climb.frenchies.common.entity.frenchie.backpack;

import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.SavedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;

public final class DogBackpack {
    private final FrenchieEntity dog;
    private final SavedStack worn = new SavedStack("FrenchieBackpack");
    private UUID custody;

    public DogBackpack(FrenchieEntity dog) {
        this.dog = dog;
    }

    public ItemStack wornStack() {
        return worn.get();
    }

    public record Colors(int main, int accent) {
        static final Colors LEATHER = new Colors(0xFF86502C, 0xFFBE854C);
    }

    public static Colors colors(ItemStack stack) {
        return DogBackpackIntegration.isBackpack(stack) ? DogBackpackIntegration.colors(stack) : Colors.LEATHER;
    }

    public String menuKey() {
        return dog.getId() + ":" + custody;
    }

    public boolean canAccess(Player player) {
        return dog.canOwnerInteract(player);
    }

    public boolean claimsInteraction(Player player, InteractionHand hand) {
        if (!DogBackpackIntegration.enabled() || !dog.isAlive() || !dog.isTame() || !dog.isOwnedBy(player)) return false;
        return DogBackpackIntegration.isBackpack(player.getItemInHand(hand));
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!claimsInteraction(player, hand)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer owner && canAccess(owner)) {
            ItemStack held = owner.getItemInHand(hand);
            if (worn.occupied()) {
                tell(owner, "occupied");
            } else if (held.getCount() == 1) {
                // Move the backing stack itself. An independent stack could share its storage UUID.
                owner.setItemInHand(hand, ItemStack.EMPTY);
                setWorn(held);
                owner.playSound(SoundEvents.ITEM_PICKUP, 1.0F, 1.0F);
                tell(owner, "equipped");
            }
        }
        return InteractionResult.SUCCESS;
    }

    public boolean available() {
        return DogBackpackIntegration.enabled() && !worn.get().isEmpty();
    }

    public void open(ServerPlayer owner) {
        if (available() && canAccess(owner)) DogBackpackIntegration.open(owner, dog);
    }

    public void remove(ServerPlayer owner) {
        if (!available() || !canAccess(owner)) return;
        DogBackpackIntegration.close(owner, dog);
        int slot = owner.getInventory().getFreeSlot();
        if (slot < 0) {
            tell(owner, "inventory_full");
            return;
        }
        ItemStack returned = worn.get();
        setWorn(ItemStack.EMPTY);
        owner.getInventory().setItem(slot, returned);
        owner.playSound(SoundEvents.ITEM_PICKUP, 1.0F, 1.0F);
        tell(owner, "removed");
    }

    private void tell(ServerPlayer owner, String action) {
        CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.backpack." + action, dog.getName()));
    }

    private void setWorn(ItemStack stack) {
        worn.set(stack);
        updateCustody();
    }

    private void updateCustody() {
        custody = worn.get().isEmpty() ? null : UUID.randomUUID();
        sync();
    }

    public void sync() {
        dog.syncBackpack(worn.get());
    }

    public void save(ValueOutput output) {
        worn.save(output);
    }

    public void load(ValueInput input) {
        worn.load(input, dog.registryAccess());
        updateCustody();
    }

    public void dropOnDeath(ServerLevel level) {
        worn.preserveOnDeath(level, dog);
        if (worn.get().isEmpty()) return;
        if (dog.getOwner() instanceof ServerPlayer owner) DogBackpackIntegration.close(owner, dog);
        ItemStack dropped = worn.get();
        setWorn(ItemStack.EMPTY);
        //? if >=26.1 {
        dog.spawnAtLocation(level, dropped);
        //?} else {
        /*dog.spawnAtLocation(dropped);
        *///?}
    }
}
