package net.j40climb.frenchies.compat;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** Writes the shared Frenchie save fields using the world's item and component registries. */
public record ValueOutput(CompoundTag tag, HolderLookup.Provider registries) {
    public CompoundTag buildResult() { return tag; }
    public void putBoolean(String key, boolean value) { tag.putBoolean(key, value); }
    public void putInt(String key, int value) { tag.putInt(key, value); }
    public void putLong(String key, long value) { tag.putLong(key, value); }
    public void putString(String key, String value) { tag.putString(key, value); }

    public <T> void store(String key, Codec<T> codec, T value) {
        tag.put(key, codec.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), value).getOrThrow());
    }
}
