package net.j40climb.frenchies.common.entity.frenchie;

import com.mojang.logging.LogUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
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
        stack = unresolved == null ? ItemStack.EMPTY : decode(unresolved, registries);
        if (!stack.isEmpty()) unresolved = null;
    }

    static ItemStack decode(CompoundTag raw, HolderLookup.Provider registries) {
        return ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), raw)
                .result().orElse(ItemStack.EMPTY);
    }

    public void preserveOnDeath(ServerLevel level, FrenchieEntity dog) {
        if (unresolved == null) return;
        if (dog.getOwnerReference() == null) {
            LogUtils.getLogger().warn("Cannot assign recovery for ownerless Frenchie {}", dog.getUUID());
            return;
        }
        StackRecovery.get(level.getServer()).keep(dog.getOwnerReference().getUUID(), unresolved);
        unresolved = null;
    }

    public void save(ValueOutput output) {
        if (unresolved != null) output.store(key, CompoundTag.CODEC, unresolved);
        else if (!stack.isEmpty()) output.store(key, ItemStack.CODEC, stack);
    }
}
