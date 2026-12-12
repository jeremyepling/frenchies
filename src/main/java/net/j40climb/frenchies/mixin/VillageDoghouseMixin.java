package net.j40climb.frenchies.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
abstract class VillageDoghouseMixin {
    //? if <26.4 {
    @Shadow @Final private Registry<StructureTemplatePool> pools;
    //?}
    @Shadow @Final private List<? super PoolElementStructurePiece> pieces;
    @Unique private StructurePoolElement frenchies$doghouse;
    @Unique private boolean frenchies$doghousePlaced;

    // The primary pool is shuffled before the fallback. Offer the house at normal village
    // house sockets until the vanilla attachment and collision checks accept one.
    @WrapOperation(method = "tryPlacingChildren", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool;getShuffledTemplates(Lnet/minecraft/util/RandomSource;)Ljava/util/List;"))
    private List<StructurePoolElement> frenchies$offerDoghouse(StructureTemplatePool pool, RandomSource random,
                                                               Operation<List<StructurePoolElement>> original
                                                               //? if >=26.4 {
                                                               /*, @com.llamalad7.mixinextras.sugar.Local net.minecraft.resources.ResourceKey<StructureTemplatePool> poolName
                                                               *///?}
    ) {
        List<StructurePoolElement> candidates = original.call(pool, random);
        if (frenchies$doghousePlaced || !CompanionSettings.villageDoghouses()) return candidates;
        //? if <26.4 {
        Identifier key = pools.getKey(pool);
        //?} else {
        /*Identifier key = poolName.identifier();
        *///?}
        if (key == null || !key.getNamespace().equals("minecraft")) return candidates;
        String style = switch (key.getPath()) {
            case "village/plains/houses" -> "plains";
            case "village/desert/houses" -> "desert";
            case "village/savanna/houses" -> "savanna";
            case "village/snowy/houses" -> "snowy";
            case "village/taiga/houses" -> "taiga";
            default -> null;
        };
        if (style == null) return candidates;
        if (frenchies$doghouse == null) {
            frenchies$doghouse = StructurePoolElement.single("frenchies:village/" + style + "/doghouse")
                    .apply(StructureTemplatePool.Projection.RIGID);
        } else {
            for (Object piece : pieces) {
                if (piece instanceof PoolElementStructurePiece placed && placed.getElement() == frenchies$doghouse) {
                    frenchies$doghousePlaced = true;
                    return candidates;
                }
            }
        }
        List<StructurePoolElement> choices = new ArrayList<>(candidates.size() + 1);
        choices.add(frenchies$doghouse);
        choices.addAll(candidates);
        return choices;
    }
}
