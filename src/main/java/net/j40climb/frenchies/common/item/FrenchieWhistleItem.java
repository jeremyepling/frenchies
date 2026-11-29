package net.j40climb.frenchies.common.item;

import net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
    public InteractionResult useOn(UseOnContext context) {
        var pos = context.getClickedPos();
        if (!context.getLevel().getBlockState(pos).is(FrenchieRegistry.DOG_BED.get())) return InteractionResult.PASS;
        if (context.getPlayer() instanceof ServerPlayer owner) {
            var dog = CompanionRoster.selectedNearby(owner, pos, 12);
            if (dog == null) {
                owner.sendOverlayMessage(Component.translatable("frenchie.frenchies.pet_bed.no_dog"));
            } else if (dog.assignPetBed(owner, pos)) {
                owner.sendOverlayMessage(Component.translatable(dog.petBed() == null
                        ? "frenchie.frenchies.pet_bed.cleared" : "frenchie.frenchies.pet_bed.assigned", dog.getName()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer owner) {
            CompanionRoster.whistle(owner, owner.isShiftKeyDown());
            owner.getCooldowns().addCooldown(owner.getItemInHand(hand), 8);
        }
        return InteractionResult.SUCCESS;
    }
}
