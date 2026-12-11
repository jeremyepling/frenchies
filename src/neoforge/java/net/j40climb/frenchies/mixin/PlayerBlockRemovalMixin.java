package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.assistance.DiggingAssistantEvents;
import net.j40climb.frenchies.common.entity.frenchie.play.TreeStickSearch;
import net.j40climb.frenchies.common.block.MailboxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
abstract class PlayerBlockRemovalMixin {
    @Shadow protected ServerLevel level;
    @Shadow @Final protected ServerPlayer player;

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void frenchies$protectMailbox(BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (level.getBlockEntity(pos) instanceof MailboxBlockEntity box && box.owner() != null && !box.ownedBy(player))
            result.setReturnValue(false);
    }

    // NeoForge's creative and survival break paths both return the actual removal result here.
    @Inject(method = "removeBlock", at = @At("RETURN"))
    //? if >=26.1 {
    private void frenchies$afterPlayerRemoval(BlockPos pos, BlockState state, boolean canHarvest, ItemStack tool,
                                             CallbackInfoReturnable<Boolean> result) {
    //?} else {
    /*private void frenchies$afterPlayerRemoval(BlockPos pos, BlockState state, boolean canHarvest,
                                              CallbackInfoReturnable<Boolean> result) {
        ItemStack tool = player.getMainHandItem();
    *///?}
        if (result.getReturnValueZ()) {
            DiggingAssistantEvents.ownerDigs(level, player, pos, state, tool);
            TreeStickSearch.ownerChops(level, player, pos, state);
        }
    }
}
