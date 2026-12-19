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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
//? if neoforge {
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.function.Consumer;
//?}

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
        var inventory = owner.getInventory();
        try {
            place(h, owner, ordinary, new ItemStack(bedBlock));
            h.assertTrue(level.getBlockState(ordinary).is(bedBlock) && owner.getMainHandItem().isEmpty()
                            && dogs(h, yard).isEmpty() && whistleCount(h, owner, yard, 0),
                    "Placing an ordinary dog bed must furnish the yard without adding a Frenchie or whistle");

            var crafted = craft(h);
            h.assertTrue(crafted.is(bedBlock.asItem()) && crafted.getCount() == 1,
                    "The dog bed recipe must produce one bed");
            inventory.setSelectedSlot(0);
            for (int slot = 1; slot < Inventory.INVENTORY_SIZE; slot++) {
                inventory.setItem(slot, new ItemStack(Items.STONE, 64));
            }
            owner.setItemInHand(HAND, crafted);
            h.assertTrue(inventory.getFreeSlot() == -1, "The invitation bed must occupy the last inventory slot");
            level.setBlockAndUpdate(original.above(), Blocks.STONE.defaultBlockState());
            var before = crafted.copy();
            place(h, owner, original, crafted);
            h.assertTrue(level.getBlockState(original).isAir() && dogs(h, yard).isEmpty()
                            && ItemStack.matches(owner.getMainHandItem(), before) && whistleCount(h, owner, yard, 0),
                    "A blocked placement must preserve the invitation without adding a Frenchie or whistle");

            level.removeBlock(original.above(), false);
            //? if neoforge {
            vetoPlacement(h, owner, original, owner.getMainHandItem());
            h.assertTrue(level.getBlockState(original).isAir() && dogs(h, yard).isEmpty()
                            && ItemStack.matches(owner.getMainHandItem(), before) && whistleCount(h, owner, yard, 0),
                    "A canceled placement must preserve the invitation without adding a bed, Frenchie or whistle");
            //?}

            place(h, owner, original, owner.getMainHandItem());
            h.assertTrue(level.getBlockState(original).is(bedBlock) && inventory.countItem(bedBlock.asItem()) == 0,
                    "The unobstructed retry must consume one crafted bed and place it");
            var spawned = dogs(h, yard);
            h.assertTrue(spawned.size() == 1, "One crafted bed must create exactly one Frenchie");
            var dog = spawned.getFirst();
            var id = dog.getUUID();
            var home = GlobalPos.of(level.dimension(), original);
            h.assertTrue(dog.isTame() && dog.isOwnedBy(owner) && dog.isPersistenceRequired()
                            && home.equals(dog.petBed()),
                    "Placement must immediately tame the persistent Frenchie and assign it to the new bed");
            h.assertTrue(owner.getMainHandItem().is(whistle) && whistleCount(h, owner, yard, 1)
                            && inventory.countItem(Items.STONE) == 64 * (Inventory.INVENTORY_SIZE - 1),
                    "Placement with a full inventory must immediately put the whistle in the slot freed by the bed");

            h.startSequence().thenExecuteAfter(1, () -> {
                try {
                    h.assertTrue(owner.getMainHandItem().is(whistle) && whistleCount(h, owner, yard, 1),
                            "The whistle must remain in the player's inventory on the next tick");
                    var restored = CompanionTravelTests.reload(h, dog);
                    h.assertTrue(restored.isTame() && restored.isOwnedBy(owner) && home.equals(restored.petBed()),
                            "The serialized dog must retain ownership and its assigned bed");

                    int slot = 1;
                    inventory.setItem(slot, ItemStack.EMPTY);
                    inventory.setSelectedSlot(slot);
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
                                    && inventory.countItem(bedBlock.asItem()) == 1,
                            "The player could not recover the sole bed from the world");

                    place(h, owner, moved, owner.getMainHandItem());
                    h.assertTrue(level.getBlockState(moved).is(bedBlock) && owner.getMainHandItem().isEmpty(),
                            "The recovered bed could not be placed at the second site");
                } catch (RuntimeException | Error failure) {
                    CompanionTravelTests.disconnect(owner);
                    throw failure;
                }
            }).thenExecuteAfter(5, () -> {
                try {
                    var remaining = dogs(h, yard);
                    h.assertTrue(remaining.size() == 1 && remaining.getFirst().getUUID().equals(id)
                                    && remaining.getFirst().isOwnedBy(owner) && whistleCount(h, owner, yard, 1),
                            "Moving the recovered bed must preserve the original adopted Frenchie and whistle");
                    owner.setGameMode(GameType.CREATIVE);
                    var creative = h.absolutePos(new BlockPos(6, 1, 6));
                    var invitation = craft(h);
                    //? if neoforge {
                    var unspent = invitation.copy();
                    vetoPlacement(h, owner, creative, invitation);
                    h.assertTrue(level.getBlockState(creative).isAir() && dogs(h, yard).size() == 1
                                    && ItemStack.matches(owner.getMainHandItem(), unspent) && whistleCount(h, owner, yard, 1),
                            "A canceled Creative placement must preserve the invitation, original dog and whistle");
                    invitation = owner.getMainHandItem();
                    //?}
                    place(h, owner, creative, invitation);
                    var adopted = dogs(h, yard);
                    h.assertTrue(level.getBlockState(creative).is(bedBlock) && adopted.size() == 2
                                    && adopted.stream().anyMatch(other -> !other.getUUID().equals(id)
                                            && other.isTame() && other.isOwnedBy(owner)
                                            && GlobalPos.of(level.dimension(), creative).equals(other.petBed()))
                                    && ItemStack.matches(owner.getMainHandItem(), new ItemStack(bedBlock)),
                            "Creative placement must adopt one more Frenchie and leave an ordinary bed in hand");
                    h.assertTrue(whistleCount(h, owner, yard, 1),
                            "A second adoption must leave the player with their existing whistle");
                    var reused = h.absolutePos(new BlockPos(3, 1, 6));
                    place(h, owner, reused, owner.getMainHandItem());
                    h.assertTrue(level.getBlockState(reused).is(bedBlock) && dogs(h, yard).size() == 2
                                    && whistleCount(h, owner, yard, 1),
                            "Reusing the Creative bed must leave both adopted Frenchies and the existing whistle");
                } finally {
                    CompanionTravelTests.disconnect(owner);
                }
            }).thenSucceed();
        } catch (RuntimeException | Error failure) {
            CompanionTravelTests.disconnect(owner);
            throw failure;
        }
    }

    static void offhandAdoption(GameTestHelper h) {
        var level = h.getLevel();
        var owner = CompanionTravelTests.player(h, 4.5, 5.5);
        var bed = h.absolutePos(new BlockPos(3, 1, 3));
        var yard = new AABB(bed).inflate(8);
        var inventory = owner.getInventory();
        var filler = new ItemStack(Items.STONE, 64);
        try {
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                inventory.setItem(slot, filler.copy());
            }
            h.assertTrue(inventory.getFreeSlot() == -1, "Offhand adoption must start with a full main inventory");

            place(h, owner, bed, InteractionHand.OFF_HAND, craft(h));
            var adopted = dogs(h, yard);
            h.assertTrue(level.getBlockState(bed).is(FrenchieRegistry.DOG_BED.get()) && adopted.size() == 1
                            && adopted.getFirst().isTame() && adopted.getFirst().isOwnedBy(owner)
                            && GlobalPos.of(level.dimension(), bed).equals(adopted.getFirst().petBed()),
                    "Offhand placement must place the bed and adopt one Frenchie assigned to it");
            var offhand = owner.getOffhandItem();
            h.assertTrue(offhand.is(FrenchieRegistry.FRENCHIE_WHISTLE.get()) && offhand.getCount() == 1,
                    "The whistle must occupy the offhand slot freed by the consumed bed");
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                h.assertTrue(ItemStack.matches(inventory.getItem(slot), filler),
                        "Offhand adoption changed main inventory slot " + slot);
            }
            h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, yard).isEmpty(),
                    "Offhand adoption must keep the whistle and inventory contents out of the world");
            h.succeed();
        } finally {
            CompanionTravelTests.disconnect(owner);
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
        place(h, player, pos, HAND, stack);
    }

    //? if neoforge {
    private static void vetoPlacement(GameTestHelper h, ServerPlayer owner, BlockPos pos, ItemStack stack) {
        boolean[] canceled = {false};
        Consumer<BlockEvent.EntityPlaceEvent> listener = event -> {
            if (event.getLevel() == h.getLevel() && event.getEntity() == owner && event.getPos().equals(pos)) {
                event.setCanceled(true);
                canceled[0] = true;
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, BlockEvent.EntityPlaceEvent.class, listener);
        try {
            place(h, owner, pos, stack);
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
        h.assertTrue(canceled[0], "The NeoForge listener must veto the owner's placement at the invitation site");
    }
    //?}

    private static void place(GameTestHelper h, ServerPlayer player, BlockPos pos, InteractionHand hand, ItemStack stack) {
        player.setItemInHand(hand, stack);
        var floor = pos.below();
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, floor, false);
        player.gameMode.useItemOn(player, h.getLevel(), player.getItemInHand(hand), hand, hit);
    }

    private static List<FrenchieEntity> dogs(GameTestHelper h, AABB yard) {
        return h.getLevel().getEntitiesOfClass(FrenchieEntity.class, yard);
    }

    private static boolean whistleCount(GameTestHelper h, ServerPlayer player, AABB yard, int count) {
        var whistle = FrenchieRegistry.FRENCHIE_WHISTLE.get();
        return player.getInventory().countItem(whistle) == count
                && h.getLevel().getEntitiesOfClass(ItemEntity.class, yard, entity -> entity.getItem().is(whistle)).isEmpty();
    }
}
