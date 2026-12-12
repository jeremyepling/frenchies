package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Keep the normal interaction hitbox. A melee swing can reach another target behind the companion. */
@Mixin(Minecraft.class)
abstract class CompanionAttackMixin {
    @ModifyArg(method = "startAttack", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V"))
    private Entity frenchies$attackThroughCompanion(Entity target) {
        if (!(target instanceof FrenchieEntity dog) || !dog.isTame()) return target;
        var player = ((Minecraft) (Object) this).player;
        //? if >=26.1 {
        var reach = player.getAttackRangeWith(player.getMainHandItem());
        var hit = reach.getClosesetHit(player, 1F, entity -> entity.isPickable() && !entity.isSpectator()
                && !(entity instanceof FrenchieEntity other && other.isTame()));
        if (hit instanceof EntityHitResult behind && reach.isInRange(player, behind.getLocation())) return behind.getEntity();
        //?} else {
        /*double range = player.entityInteractionRange();
        var start = player.getEyePosition();
        var ray = player.getViewVector(1.0F).scale(range);
        var block = player.pick(range, 1.0F, false);
        double maxDistance = start.distanceToSqr(block.getLocation());
        var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(player, start, start.add(ray),
                player.getBoundingBox().expandTowards(ray).inflate(1), entity -> entity.isPickable() && !entity.isSpectator()
                        && !(entity instanceof FrenchieEntity other && other.isTame()), maxDistance);
        if (hit != null) return hit.getEntity();
        *///?}
        return target;
    }
}
