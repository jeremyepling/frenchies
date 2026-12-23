package net.j40climb.frenchies.common.entity.frenchie.recall;

import java.util.UUID;
import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;

import static net.j40climb.frenchies.common.entity.frenchie.recall.CompanionRoster.TYPE;

/** Inspect the existing save without selecting, tracking or loading a companion. */
public final class RosterAssertions {
    private RosterAssertions() {}

    private static CompoundTag entry(ServerLevel level, UUID id) {
        var roster = level.getServer().getDataStorage().get(TYPE);
        if (roster == null) return new CompoundTag();
        var root = (CompoundTag) TYPE.codec().encodeStart(NbtOps.INSTANCE, roster).getOrThrow();
        var dogs = (CompoundTag) root.get("dogs");
        return dogs.get(id.toString()) instanceof CompoundTag dog ? dog : new CompoundTag();
    }

    public static String describe(ServerLevel level, UUID id) {
        return describe(entry(level, id));
    }

    private static String describe(CompoundTag row) {
        return "state=" + row.get("state") + ", location=" + row.get("location") + ", stored=" + row.contains("dog");
    }

    public static void pending(GameTestHelper h, UUID id, UUID owner, ChunkPos remote) {
        var row = entry(h.getLevel(), id);
        h.assertTrue(CompanionNbt.uuid(row, "owner").filter(owner::equals).isPresent()
                        && GlobalPos.CODEC.parse(NbtOps.INSTANCE, row.get("location")).result()
                            .filter(pos -> pos.dimension().equals(h.getLevel().dimension())
                                    && ChunkPos.containing(pos.pos()).equals(remote)).isPresent()
                        && StringTag.valueOf("DISMISSING").equals(row.get("state")) && !row.contains("dog"),
                "Whistle did not queue dismissal at " + remote + ": " + describe(row));
    }

    public static void dismissed(GameTestHelper h, UUID id, UUID owner, ItemStack toy) {
        var level = h.getLevel();
        var row = entry(level, id);
        h.assertTrue(level.getServer().getPlayerList().getPlayer(owner) == null && level.getEntity(id) == null
                        && StringTag.valueOf("DISMISSED").equals(row.get("state")) && row.contains("dog"),
                "Offline dismissal incomplete: " + describe(row));
        var saved = (CompoundTag) row.get("dog");
        h.assertTrue(CompanionNbt.uuid(saved, "UUID").filter(id::equals).isPresent()
                        && CompanionNbt.uuid(saved, "Owner").filter(owner::equals).isPresent(),
                "Stored dog or owner changed during dismissal");
        //? if >=26.1 {
        var offhand = saved.getCompoundOrEmpty("equipment").getCompoundOrEmpty("offhand");
        //?} else {
        /*var offhand = saved.getList("HandItems", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(1);
        *///?}
        var stack = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), offhand);
        h.assertTrue(stack.result().filter(item -> ItemStack.matches(item, toy)).isPresent(),
                "Stored dog lost its named offhand toy: " + offhand);
    }

    public static void restored(GameTestHelper h, UUID id) {
        var row = entry(h.getLevel(), id);
        h.assertTrue(StringTag.valueOf("ACTIVE").equals(row.get("state")) && !row.contains("dog"), "Recall retained a stored copy of the dog");
    }
}
