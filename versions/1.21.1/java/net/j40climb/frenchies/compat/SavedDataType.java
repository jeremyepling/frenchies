package net.j40climb.frenchies.compat;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

/** A registry-aware codec for overworld SavedData on 1.21.1. */
public record SavedDataType<T extends SavedData>(ResourceLocation id, Supplier<T> initial, Codec<T> codec,
                                                  DataFixTypes dataFixType) {
    public String fileName() {
        return id.getNamespace() + "_" + id.getPath();
    }

    public SavedData.Factory<T> factory() {
        return new SavedData.Factory<>(initial, (tag, registries) ->
                codec.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow(), dataFixType);
    }

    public CompoundTag write(T data, CompoundTag tag, HolderLookup.Provider registries) {
        return tag.merge((CompoundTag) codec.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), data).getOrThrow());
    }
}
