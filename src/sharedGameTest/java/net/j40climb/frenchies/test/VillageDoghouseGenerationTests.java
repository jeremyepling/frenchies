package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;

import java.util.List;

final class VillageDoghouseGenerationTests {
    static void generation(GameTestHelper h) {
        for (var village : List.of(BuiltinStructures.VILLAGE_PLAINS, BuiltinStructures.VILLAGE_TAIGA,
                BuiltinStructures.VILLAGE_SAVANNA, BuiltinStructures.VILLAGE_SNOWY, BuiltinStructures.VILLAGE_DESERT)) {
            SinglePoolElement doghouse = generateHouse(h, village);
            if (village.equals(BuiltinStructures.VILLAGE_PLAINS)) placeAcrossBoundary(h, doghouse);
        }
        h.succeed();
    }

    private static SinglePoolElement generateHouse(GameTestHelper h, ResourceKey<Structure> village) {
        var level = h.getLevel();
        var entry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(village);
        var generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        var expected = Identifier.fromNamespaceAndPath("frenchies",
                village.identifier().getPath().replace("village_", "village/") + "/doghouse");
        // The test dimension has one biome. Bypass only biome eligibility so every style uses
        // its real vanilla registry entry, road attachments, collision checks and template data.
        for (long seed = 1; seed <= 4; seed++) {
            var start = entry.value().generate(entry, level.dimension(), level.registryAccess(), generator,
                    generator.getBiomeSource(),
                    //? if >=26.3 {
                    /*random.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED),
                    *///?}
                    random, templates(level), seed, new ChunkPos(0, 0),
                    //? if <26.4 {
                    0,
                    //?}
                    level, biome -> true);
            var houses = start.getPieces().stream()
                    .filter(PoolElementStructurePiece.class::isInstance).map(PoolElementStructurePiece.class::cast)
                    .map(PoolElementStructurePiece::getElement)
                    .filter(SinglePoolElement.class::isInstance).map(SinglePoolElement.class::cast)
                    //? if >=26.1 {
                    .filter(piece -> expected.equals(piece.getTemplateLocation())).toList();
                    //?} else {
                    /*.filter(piece -> ((net.j40climb.frenchies.mixin.SinglePoolTemplateAccess) piece)
                            .frenchies$template().left().filter(expected::equals).isPresent()).toList();
                    *///?}
            h.assertTrue(houses.size() <= 1, "Duplicate doghouses in " + village.identifier() + " at seed " + seed);
            if (!houses.isEmpty()) return houses.getFirst();
        }
        throw new IllegalStateException("No doghouse fit a generated " + village.identifier() + " village in four seeds");
    }

    private static void placeAcrossBoundary(GameTestHelper h, SinglePoolElement house) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(1, 1, 1));
        var bed = origin.offset(3, 1, 4);
        // Worldgen realizes a piece once per intersecting chunk. Model two disjoint clipping
        // boxes, with the pet in the first and the feeding station in the second.
        for (var clip : List.of(BoundingBox.fromCorners(origin, origin.offset(3, 4, 6)),
                BoundingBox.fromCorners(origin.offset(4, 0, 0), origin.offset(6, 4, 6)))) {
            h.assertTrue(house.place(templates(level), level, level.structureManager(),
                    level.getChunkSource().getGenerator(), origin, origin, Rotation.NONE, clip, level.getRandom(),
                    LiquidSettings.IGNORE_WATERLOGGING, false), "Could not realize the village doghouse");
        }
        h.assertTrue(level.getBlockState(bed).is(FrenchieRegistry.DOG_BED.get())
                        && level.getBlockState(origin.offset(1, 1, 1)).isAir()
                        && level.getBlockState(origin.offset(5, 1, 1)).is(FrenchieRegistry.FEEDING_STATION.get()),
                "Generated doghouse should have its bed, one feeding station and an open yard");
        var dogs = level.getEntitiesOfClass(FrenchieEntity.class, new AABB(bed).inflate(2));
        h.assertTrue(dogs.size() == 1 && !dogs.getFirst().isTame() && dogs.getFirst().isPersistenceRequired(),
                "Doghouse must generate exactly one persistent, adoptable Frenchie");
        h.assertTrue(GlobalPos.of(level.dimension(), bed).equals(dogs.getFirst().petBed()),
                "Generated Frenchie did not bind to its own bed");
        var restored = CompanionTravelTests.reload(h, dogs.getFirst());
        h.assertTrue(restored.isPersistenceRequired() && bed.equals(restored.getHomePosition())
                        && level.getEntitiesOfClass(FrenchieEntity.class, new AABB(bed).inflate(2)).size() == 1,
                "Reloading the village dog lost its home or duplicated the original");
    }

    private static StructureTemplateManager templates(ServerLevel level) {
        //? if <26.3 {
        return level.getStructureManager();
        //?} else {
        /*return level.getStructureTemplateManager();
        *///?}
    }
}
