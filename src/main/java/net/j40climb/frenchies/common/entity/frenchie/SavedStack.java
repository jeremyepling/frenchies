package net.j40climb.frenchies.common.entity.frenchie;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** A missing item or component provider must not turn an occupied slot into free space. */
public final class SavedStack {
    private final String key;
    private ItemStack stack = ItemStack.EMPTY;
    private @Nullable CompoundTag unresolved;

    public SavedStack(String key) {
        this.key = key;
    }

    public ItemStack get() {
        return stack;
    }

    public boolean unresolved() {
        return unresolved != null;
    }

    public boolean occupied() {
        return unresolved() || !stack.isEmpty();
    }

    public void set(ItemStack value) {
        if (unresolved()) throw new IllegalStateException("Cannot replace unresolved " + key);
        stack = value;
    }

    public void load(ValueInput input, HolderLookup.Provider registries) {
        unresolved = input.read(key, CompoundTag.CODEC).orElse(null);
        stack = unresolved == null ? ItemStack.EMPTY : ItemStack.CODEC
                .parse(registries.createSerializationContext(NbtOps.INSTANCE), unresolved)
                .result().orElse(ItemStack.EMPTY);
        if (!stack.isEmpty()) unresolved = null;
    }

    public void save(ValueOutput output) {
        if (unresolved != null) output.store(key, CompoundTag.CODEC, unresolved);
        else if (!stack.isEmpty()) output.store(key, ItemStack.CODEC, stack);
    }
}
