package net.j40climb.frenchies.common.item;

import java.util.Comparator;
import java.util.List;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.SqueakyToyProjectile;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SqueakyToyItem extends Item {
    public static final int MAX_CHARGE_TICKS = 20;

    private static final int USE_DURATION = 72000;
    private static final int COOLDOWN_TICKS = 16;
    private static final int HEARING_RANGE = 12;
    private static final int MAX_LISTENERS = 6;
    private static final int MAX_AUDIENCE = 3;

    public SqueakyToyItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(held)) return InteractionResult.CONSUME;
        if (player.isShiftKeyDown()) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel server) {
            player.getCooldowns().addCooldown(held, COOLDOWN_TICKS);
            squeak(server, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return USE_DURATION;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.TRIDENT;
    }

    @Override
    public boolean useOnRelease(ItemStack stack) {
        return true;
    }

    @Override
    public boolean releaseUsing(ItemStack held, Level level, LivingEntity user, int remainingTicks) {
        if (!(user instanceof Player player) || held.isEmpty()) return false;
        if (!(level instanceof ServerLevel server)) return true;

        float charge = Mth.clamp((USE_DURATION - remainingTicks) / (float) MAX_CHARGE_TICKS, 0, 1);
        double speed = Mth.lerp(charge, 0.32, 1.0);
        double lift = Mth.lerp(charge, 0.17, 0.32);
        Vec3 velocity = player.getLookAngle().scale(speed).add(0, lift, 0);
        var thrown = new SqueakyToyProjectile(server, player, held, velocity);
        if (!server.addFreshEntity(thrown)) return false;

        player.getCooldowns().addCooldown(held, COOLDOWN_TICKS);
        // A throw transfers the held toy to the projectile, even in Creative.
        held.shrink(1);
        return true;
    }

    public static void offerFetch(ServerLevel level, Player player, ItemEntity toy) {
        for (FrenchieEntity dog : listeners(level, player)) {
            if (dog.isOwnedBy(player) && dog.toyPlay().fetch(toy)) break;
        }
    }

    public static void squeak(ServerLevel level, Entity source) {
        level.playSound(null, source.blockPosition(), FrenchieRegistry.TOY_SQUEAK.get(),
                source instanceof Player ? SoundSource.PLAYERS : SoundSource.NEUTRAL, 0.5F,
                0.93F + source.getRandom().nextFloat() * 0.14F);
        List<FrenchieEntity> listeners = listeners(level, source);
        int audience = 0;
        for (FrenchieEntity dog : listeners) {
            if (dog.toyPlay().watching(source)) audience++;
        }
        for (int i = 0; i < Math.min(MAX_LISTENERS, listeners.size()); i++) {
            FrenchieEntity dog = listeners.get(i);
            if (dog.toyPlay().hear(source, audience < MAX_AUDIENCE)) audience++;
        }
    }

    private static List<FrenchieEntity> listeners(ServerLevel level, Entity source) {
        List<FrenchieEntity> dogs = level.getEntitiesOfClass(FrenchieEntity.class,
                source.getBoundingBox().inflate(HEARING_RANGE), dog -> dog != source && dog.isAlive()
                        && dog.distanceToSqr(source) <= HEARING_RANGE * HEARING_RANGE && dog.hasLineOfSight(source));
        dogs.sort(Comparator.comparingDouble(dog -> dog.distanceToSqr(source)));
        return dogs;
    }
}
