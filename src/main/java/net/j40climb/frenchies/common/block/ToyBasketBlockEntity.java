package net.j40climb.frenchies.common.block;

import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
*///?}

public final class ToyBasketBlockEntity extends BlockEntity {
    public static final int BALL = 0;
    public static final int BUBBLES = 1;
    private final ItemStack[] toys = {ItemStack.EMPTY, ItemStack.EMPTY};

    public ToyBasketBlockEntity(BlockPos pos, BlockState state) {
        super(FrenchieRegistry.TOY_BASKET_TYPE.get(), pos, state);
    }

    public ItemStack getToy(int slot) {
        return toys[slot].copy();
    }

    public boolean hasToy(int slot) {
        return !toys[slot].isEmpty();
    }

    boolean insert(int slot, ItemStack held, boolean creative) {
        if (hasToy(slot) || !held.is(slot == BALL ? FrenchieRegistry.SQUEAKY_TOY.get() : FrenchieRegistry.BUBBLE_TOY.get())) return false;
        toys[slot] = creative ? held.copyWithCount(1) : held.split(1);
        changed(slot);
        return true;
    }

    ItemStack take(int slot) {
        ItemStack toy = toys[slot];
        if (!toy.isEmpty()) {
            toys[slot] = ItemStack.EMPTY;
            changed(slot);
        }
        return toy;
    }

    private void changed(int slot) {
        setChanged();
        level.setBlock(worldPosition, getBlockState().setValue(
                slot == BALL ? ToyBasketBlock.HAS_BALL : ToyBasketBlock.HAS_BUBBLES, hasToy(slot)), Block.UPDATE_ALL);
    }

    void dropToys() {
        for (int slot = 0; slot < toys.length; slot++) {
            ItemStack toy = toys[slot];
            toys[slot] = ItemStack.EMPTY;
            if (!toy.isEmpty()) Block.popResource(level, worldPosition, toy);
        }
    }

    //? if >=26.1 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        dropToys();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        toys[BALL] = input.read("Ball", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        toys[BUBBLES] = input.read("Bubbles", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (hasToy(BALL)) output.store("Ball", ItemStack.CODEC, toys[BALL]);
        if (hasToy(BUBBLES)) output.store("Bubbles", ItemStack.CODEC, toys[BUBBLES]);
    }
    //?} else {
    /*@Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        toys[BALL] = ItemStack.parseOptional(registries, tag.getCompound("Ball"));
        toys[BUBBLES] = ItemStack.parseOptional(registries, tag.getCompound("Bubbles"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (hasToy(BALL)) tag.put("Ball", toys[BALL].save(registries));
        if (hasToy(BUBBLES)) tag.put("Bubbles", toys[BUBBLES].save(registries));
    }
    *///?}
}
