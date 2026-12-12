package net.j40climb.frenchies.common.item;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A reward, not breeding food. No provider classes are needed to feed a treat. */
public final class DogTreatItem extends Item {
    private final float healing;
    private final boolean bowl;

    public DogTreatItem(Properties properties, float healing, boolean bowl) {
        super(properties);
        this.healing = healing;
        this.bowl = bowl;
    }

    public InteractionResult feed(FrenchieEntity dog, Player player, InteractionHand hand) {
        if (!dog.isAlive() || !dog.isTame() || !dog.isOwnedBy(player)) return InteractionResult.FAIL;
        if (dog.level().isClientSide()) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
            if (bowl) {
                ItemStack remainder = new ItemStack(Items.BOWL);
                if (held.isEmpty()) player.setItemInHand(hand, remainder);
                else if (!player.getInventory().add(remainder)) {
                    //? if >=26.1 {
                    player.spawnAtLocation((net.minecraft.server.level.ServerLevel) dog.level(), remainder);
                    //?} else {
                    /*player.spawnAtLocation(remainder);
                    *///?}
                }
            }
        }
        dog.heal(healing);
        dog.playSound(SoundEvents.GENERIC_EAT.value(), 0.7F, 1.2F);
        dog.level().broadcastEntityEvent(dog, (byte) 7);
        dog.celebrate();
        return InteractionResult.SUCCESS;
    }
}
