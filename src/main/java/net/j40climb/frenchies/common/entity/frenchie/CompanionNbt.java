package net.j40climb.frenchies.common.entity.frenchie;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.entity.Entity;
//? if >=26.1 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
//?}

/** Shared boundaries between a live companion and its stored entity data. */
public final class CompanionNbt {
    private CompanionNbt() {}

    public static CompoundTag save(Entity dog) {
        //? if >=26.1 {
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, dog.registryAccess());
        dog.saveWithoutId(output);
        return output.buildResult();
        //?} else {
        /*return dog.saveWithoutId(new CompoundTag());
        *///?}
    }

    public static void load(Entity dog, CompoundTag tag) {
        //? if >=26.1 {
        dog.load(TagValueInput.create(ProblemReporter.DISCARDING, dog.registryAccess(), tag));
        //?} else {
        /*dog.load(tag);
        *///?}
    }

    public static Optional<UUID> uuid(CompoundTag tag, String key) {
        //? if >=26.1 {
        return tag.read(key, UUIDUtil.CODEC);
        //?} else {
        /*return tag.hasUUID(key) ? Optional.of(tag.getUUID(key)) : Optional.empty();
        *///?}
    }

    public static Optional<Component> customName(CompoundTag tag, HolderLookup.Provider registries) {
        //? if >=26.1 {
        return TagValueInput.create(ProblemReporter.DISCARDING, registries, tag).read("CustomName", ComponentSerialization.CODEC);
        //?} else {
        /*if (!tag.contains("CustomName", net.minecraft.nbt.Tag.TAG_STRING)) return Optional.empty();
        try {
            return Optional.ofNullable(Component.Serializer.fromJson(tag.getString("CustomName"), registries));
        } catch (com.google.gson.JsonParseException invalidName) {
            return Optional.empty();
        }
        *///?}
    }
}
