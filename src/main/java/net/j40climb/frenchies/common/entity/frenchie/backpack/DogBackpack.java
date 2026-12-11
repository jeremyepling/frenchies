package net.j40climb.frenchies.common.entity.frenchie.backpack;

import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;

public final class DogBackpack {
    private static final String SAVE_KEY = "FrenchieBackpack";

    private final FrenchieEntity dog;
    private ItemStack worn = ItemStack.EMPTY;
    private CompoundTag unresolved;
    private UUID custody;

    public DogBackpack(FrenchieEntity dog) {
        this.dog = dog;
    }

    public ItemStack wornStack() {
        return worn;
    }

    public static ItemDisplayContext displayContext() {
        return DogBackpackIntegration.displayContext();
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
            if (!worn.isEmpty() || unresolved != null) {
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
        return DogBackpackIntegration.enabled() && !worn.isEmpty();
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
        ItemStack returned = worn;
        setWorn(ItemStack.EMPTY);
        owner.getInventory().setItem(slot, returned);
        owner.playSound(SoundEvents.ITEM_PICKUP, 1.0F, 1.0F);
        tell(owner, "removed");
    }

    private void tell(ServerPlayer owner, String action) {
        CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.backpack." + action, dog.getName()));
    }

    private void setWorn(ItemStack stack) {
        worn = stack;
        custody = worn.isEmpty() ? null : UUID.randomUUID();
        sync();
    }

    public void sync() {
        dog.syncBackpack(worn);
    }

    public void save(ValueOutput output) {
        if (!worn.isEmpty()) output.store(SAVE_KEY, ItemStack.CODEC, worn);
        else if (unresolved != null) output.store(SAVE_KEY, CompoundTag.CODEC, unresolved);
    }

    public void load(ValueInput input) {
        // Retain the serialized stack if the world is opened without its optional item provider.
        unresolved = input.read(SAVE_KEY, CompoundTag.CODEC).orElse(null);
        ItemStack stack = unresolved == null ? ItemStack.EMPTY : ItemStack.CODEC
                .parse(dog.registryAccess().createSerializationContext(NbtOps.INSTANCE), unresolved)
                .result().orElse(ItemStack.EMPTY);
        if (!stack.isEmpty()) unresolved = null;
        setWorn(stack);
    }

    public void dropOnDeath(ServerLevel level) {
        if (worn.isEmpty()) return;
        if (dog.getOwner() instanceof ServerPlayer owner) DogBackpackIntegration.close(owner, dog);
        ItemStack dropped = worn;
        setWorn(ItemStack.EMPTY);
        //? if >=26.1 {
        dog.spawnAtLocation(level, dropped);
        //?} else {
        /*dog.spawnAtLocation(dropped);
        *///?}
    }
}
