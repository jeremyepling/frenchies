package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

final class BedAdoptionGameTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void adoption(GameTestHelper h) {
        var level = h.getLevel();
        var owner = CompanionTravelTests.player(h, 4.5, 5.5);
        var bedBlock = FrenchieRegistry.DOG_BED.get();
        var whistle = FrenchieRegistry.FRENCHIE_WHISTLE.get();
        var original = h.absolutePos(new BlockPos(3, 1, 3));
        var moved = h.absolutePos(new BlockPos(6, 1, 3));
        var ordinary = h.absolutePos(new BlockPos(2, 1, 5));
        var yard = new AABB(original).inflate(8);
        try {
            place(h, owner, ordinary, new ItemStack(bedBlock));
            h.assertTrue(level.getBlockState(ordinary).is(bedBlock) && owner.getMainHandItem().isEmpty()
                            && dogs(h, yard).isEmpty(),
                    "Placing an ordinary dog bed must furnish the yard without spawning a Frenchie");

            var crafted = craft(h);
            h.assertTrue(crafted.is(bedBlock.asItem()) && crafted.getCount() == 1,
                    "The dog bed recipe must produce one bed");
            level.setBlockAndUpdate(original.above(), Blocks.STONE.defaultBlockState());
            var before = crafted.copy();
            place(h, owner, original, crafted);
            h.assertTrue(level.getBlockState(original).isAir() && dogs(h, yard).isEmpty()
                            && ItemStack.matches(owner.getMainHandItem(), before),
                    "A blocked adoption placement must preserve the crafted bed for a retry");

            level.removeBlock(original.above(), false);
            place(h, owner, original, owner.getMainHandItem());
            h.assertTrue(level.getBlockState(original).is(bedBlock) && owner.getMainHandItem().isEmpty(),
                    "The unobstructed retry must consume one crafted bed and place it");
            var spawned = dogs(h, yard);
            h.assertTrue(spawned.size() == 1, "One crafted bed must create exactly one Frenchie");
            var dog = spawned.getFirst();
            var id = dog.getUUID();
            var home = GlobalPos.of(level.dimension(), original);
            h.assertTrue(!dog.isTame() && dog.isPersistenceRequired() && home.equals(dog.petBed())
                            && owner.getInventory().countItem(whistle) == 0,
                    "Placement must create a persistent untamed dog assigned to its bed without giving a whistle");

            dog = CompanionTravelTests.reload(h, dog);
            h.assertTrue(!dog.isTame() && home.equals(dog.petBed()),
                    "An untamed Frenchie must retain its invitation bed across entity reload");
            owner.setItemInHand(HAND, new ItemStack(Items.BONE, 2));
            GameTestPlayers.interact(owner, dog, HAND);
            h.assertTrue(level.getEntity(id) == dog && dog.isOwnedBy(owner) && home.equals(dog.petBed()),
                    "Bone taming must keep the spawned dog and its bed assignment");
            h.assertTrue(owner.getMainHandItem().is(Items.BONE) && owner.getMainHandItem().getCount() == 1
                            && owner.getInventory().countItem(whistle) == 1,
                    "Bone taming must consume one bone and give one whistle");

            var restored = CompanionTravelTests.reload(h, dog);
            h.assertTrue(restored.isOwnedBy(owner) && home.equals(restored.petBed()),
                    "The serialized dog must retain ownership and its assigned bed");

            owner.setItemInHand(HAND, ItemStack.EMPTY);
            h.assertTrue(owner.gameMode.destroyBlock(original) && level.getBlockState(original).isAir(),
                    "The adopter could not break the dog bed in Survival");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(original).inflate(1),
                    entity -> entity.getItem().is(bedBlock.asItem()));
            h.assertTrue(drops.size() == 1 && drops.getFirst().getItem().getCount() == 1,
                    "Breaking the placed bed must drop exactly one bed");
            var drop = drops.getFirst();
            drop.setNoPickUpDelay();
            drop.playerTouch(owner);
            h.assertTrue(drop.isRemoved() && owner.getMainHandItem().is(bedBlock.asItem())
                            && owner.getInventory().countItem(bedBlock.asItem()) == 1,
                    "The player could not recover the sole bed from the world");

            place(h, owner, moved, owner.getMainHandItem());
            h.assertTrue(level.getBlockState(moved).is(bedBlock) && owner.getMainHandItem().isEmpty(),
                    "The recovered bed could not be placed at the second site");
            h.startSequence().thenExecuteFor(5, () -> {
                var remaining = dogs(h, yard);
                h.assertTrue(remaining.size() == 1 && remaining.getFirst().getUUID().equals(id)
                                && remaining.getFirst().isOwnedBy(owner),
                        "Moving the recovered bed must leave only the original adopted Frenchie");
                h.assertTrue(owner.getInventory().countItem(whistle) == 1,
                        "Moving the bed changed whistle custody");
            }).thenExecute(() -> {
                try {
                    owner.setGameMode(GameType.CREATIVE);
                    var creative = h.absolutePos(new BlockPos(6, 1, 6));
                    place(h, owner, creative, craft(h));
                    h.assertTrue(level.getBlockState(creative).is(bedBlock) && dogs(h, yard).size() == 2
                                    && ItemStack.matches(owner.getMainHandItem(), new ItemStack(bedBlock)),
                            "Creative placement must leave only an ordinary bed in hand after one invitation");
                    var reused = h.absolutePos(new BlockPos(3, 1, 6));
                    place(h, owner, reused, owner.getMainHandItem());
                    h.assertTrue(level.getBlockState(reused).is(bedBlock) && dogs(h, yard).size() == 2,
                            "Reusing the Creative bed must not spawn another Frenchie");
                } finally {
                    CompanionTravelTests.disconnect(owner);
                }
            }).thenSucceed();
        } catch (RuntimeException | Error failure) {
            CompanionTravelTests.disconnect(owner);
            throw failure;
        }
    }

    private static ItemStack wool(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("minecraft", id)).orElseThrow());
    }

    private static ItemStack craft(GameTestHelper h) {
        var input = CraftingInput.of(2, 2, List.of(wool("white_wool"), wool("red_wool"),
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)));
        var key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("frenchies", "dog_bed"));
        var recipe = h.getLevel().getServer().getRecipeManager().byKey(key).orElseThrow().value();
        h.assertTrue(recipe instanceof CraftingRecipe, "The registered dog bed recipe must be a crafting recipe");
        var crafting = (CraftingRecipe) recipe;
        h.assertTrue(crafting.matches(input, h.getLevel()), "White wool, red wool and planks must craft a dog bed");
        return crafting.assemble(input);
    }

    private static void place(GameTestHelper h, ServerPlayer player, BlockPos pos, ItemStack stack) {
        player.setItemInHand(HAND, stack);
        var floor = pos.below();
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, floor, false);
        player.gameMode.useItemOn(player, h.getLevel(), player.getMainHandItem(), HAND, hit);
    }

    private static List<FrenchieEntity> dogs(GameTestHelper h, AABB yard) {
        return h.getLevel().getEntitiesOfClass(FrenchieEntity.class, yard);
    }
}
