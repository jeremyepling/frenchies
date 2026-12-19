package net.j40climb.frenchies.common.item;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.travel.CompanionTravel;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** Only the recipe supplies an invitation. The placed block and its loot are ordinary beds. */
public final class DogBedItem extends BlockItem {
    private static final String INVITATION = "FrenchiesAdoption";

    // BlockItem consumes the stack after placeBlock. NeoForge can still veto the placement
    // after that. Keep the provisional dog scoped to this use, including nested events.
    private static final ThreadLocal<Placement> CURRENT = new ThreadLocal<>();

    private static final class Placement {
        final ItemStack stack;
        FrenchieEntity dog;

        Placement(ItemStack stack) { this.stack = stack; }
    }

    public DogBedItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static InteractionResult placeInvitation(UseOnContext context, Supplier<InteractionResult> use) {
        var stack = context.getItemInHand();
        if (!(context.getPlayer() instanceof ServerPlayer owner)) return use.get();
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        //? if >=26.1 {
        boolean invited = data.getBooleanOr(INVITATION, false);
        //?} else {
        /*boolean invited = data.getBoolean(INVITATION);
        *///?}
        if (!invited) return use.get();
        var previous = CURRENT.get();
        var placement = new Placement(stack);
        CURRENT.set(placement);
        try {
            var result = use.get();
            if (result.consumesAction() && placement.dog != null && placement.dog.isAlive()) {
                // Even Creative must keep the invitation when a placement event is canceled.
                if (owner.getAbilities().instabuild) {
                    CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(INVITATION));
                    stack.set(DataComponents.MAX_STACK_SIZE, stack.getItem().getDefaultInstance().getMaxStackSize());
                }
                placement.dog.adopt(owner, context.getHand());
                placement.dog = null;
            }
            return result;
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
            if (placement.dog != null) placement.dog.discard();
        }
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        var stack = context.getItemInHand();
        var placement = CURRENT.get();
        if (placement == null || placement.stack != stack || !(context.getLevel() instanceof ServerLevel level)) {
            return super.placeBlock(context, state);
        }
        var player = context.getPlayer();
        if (player == null || stack.isEmpty() || placement.dog != null) return false;

        var pos = context.getClickedPos();
        var previous = level.getBlockState(pos);
        if (!previous.getFluidState().isEmpty() || !level.getFluidState(pos.above()).isEmpty()) return false;
        var dog = FrenchieRegistry.FRENCHIE.get().create(level, EntitySpawnReason.TRIGGERED);
        if (dog == null) return false;
        double height = state.getCollisionShape(level, pos).max(Direction.Axis.Y);
        CompanionTravel.land(dog, Vec3.atBottomCenterOf(pos).add(0, height, 0), player.getYRot() + 180);
        var bounds = dog.getBoundingBox();
        if (!level.noCollision(dog, bounds) || !level.getEntitiesOfClass(LivingEntity.class, bounds).isEmpty()) return false;

        if (!super.placeBlock(context, state) || !level.getBlockState(pos).is(getBlock())) return false;
        dog.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.TRIGGERED, null);
        dog.setAdoptionHome(pos);
        if (!dog.canAdopt(player) || !level.addFreshEntity(dog)) {
            // Returning false leaves the invitation in hand. Undo only our own placement.
            if (level.getBlockState(pos).is(getBlock())) level.setBlock(pos, previous, Block.UPDATE_ALL);
            return false;
        }
        placement.dog = dog;
        return true;
    }
}
