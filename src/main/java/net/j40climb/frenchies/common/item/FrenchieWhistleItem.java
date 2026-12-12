package net.j40climb.frenchies.common.item;

import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;

import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class FrenchieWhistleItem extends Item {
    public FrenchieWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    //? if >=26.1 {
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, @Nullable EquipmentSlot slot) {
    //?} else {
    /*public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
    *///?}
        if (holder instanceof ServerPlayer owner && owner.tickCount % 20 == 0) CompanionRoster.refreshWhistle(owner, stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var pos = context.getClickedPos();
        if (!context.getLevel().getBlockState(pos).is(FrenchieRegistry.DOG_BED.get())) return InteractionResult.PASS;
        if (context.getPlayer() instanceof ServerPlayer owner) {
            var dog = CompanionRoster.selectedNearby(owner, pos, 12);
            if (dog == null) {
                CompanionMessages.overlay(owner, Component.translatable("frenchie.frenchies.pet_bed.no_dog"));
            } else if (owner.isShiftKeyDown()) {
                boolean staying = dog.stayAtPetBed(owner, pos);
                CompanionMessages.overlay(owner, Component.translatable(staying
                        ? "frenchie.frenchies.pet_bed.stay" : "frenchie.frenchies.order.busy", dog.getName()));
            } else if (dog.assignPetBed(owner, pos)) {
                CompanionMessages.overlay(owner, Component.translatable(dog.petBed() == null
                        ? "frenchie.frenchies.pet_bed.cleared" : "frenchie.frenchies.pet_bed.assigned", dog.getName()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    //? if >=26.1 {
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //?} else {
    /*public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new net.minecraft.world.InteractionResultHolder<>(useToy(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult useToy(Level level, Player player, InteractionHand hand) {
    *///?}
        if (player instanceof ServerPlayer owner) {
            CompanionRoster.whistle(owner, owner.isShiftKeyDown());
            owner.getCooldowns().addCooldown(owner.getItemInHand(hand), 8);
        }
        return InteractionResult.SUCCESS;
    }
}
