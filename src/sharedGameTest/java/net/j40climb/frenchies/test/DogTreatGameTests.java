package net.j40climb.frenchies.test;

import net.j40climb.frenchies.common.item.DogTreatItem;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

final class DogTreatGameTests {
    private static final String BISCUIT = "homemade_dog_biscuit";
    private static final String CHICKEN = "chicken_training_treat";
    private static final String STEW = "hearty_dog_stew";
    private static final InteractionHand MAIN = InteractionHand.MAIN_HAND;
    private static final InteractionHand OFF = InteractionHand.OFF_HAND;
    private static final BlockPos POT = new BlockPos(5, 2, 5);
    // Farmer's Delight's Cooking Pot menu exposes six ingredient slots, then meal, bowl and output.
    private static final int MEAL = 6;
    private static final int BOWL = 7;
    private static final int SERVING = 8;
    private static final int FIRST_PLAYER_SLOT = 9;

    static boolean hasFarmersDelight() {
        //? if fabric {
        /*return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("farmersdelight");
        *///?} else {
        return net.neoforged.fml.ModList.get().isLoaded("farmersdelight");
        //?}
    }

    static void registration(GameTestHelper h) {
        boolean provider = hasFarmersDelight();
        var recipes = h.getLevel().getServer().getRecipeManager();
        var food = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CreativeModeTabs.FOOD_AND_DRINKS);
        food.buildContents(new CreativeModeTab.ItemDisplayParameters(
                h.getLevel().enabledFeatures(), false, h.getLevel().registryAccess()));
        for (String path : List.of(BISCUIT, CHICKEN, STEW)) {
            var id = id("frenchies", path);
            var item = BuiltInRegistries.ITEM.getOptional(id);
            h.assertTrue(item.filter(DogTreatItem.class::isInstance).isPresent() == provider
                            && item.isPresent() == provider,
                    id + " registration must match Farmer's Delight availability");
            h.assertTrue(recipes.byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent() == provider,
                    id + " recipe must load only with Farmer's Delight");
            h.assertTrue(food.getDisplayItems().stream().anyMatch(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id))
                            == provider,
                    id + " visibility in Food & Drinks must match Farmer's Delight availability");
        }
        if (provider) {
            assertCraft(h, BISCUIT, Items.WHEAT, Items.EGG, Items.CARROT);
            assertCraft(h, CHICKEN, item("farmersdelight", "cooked_chicken_cuts"), Items.CARROT, Items.AIR);
        }
        h.succeed();
    }

    private static void assertCraft(GameTestHelper h, String output, Item first, Item second, Item third) {
        var input = CraftingInput.of(2, 2, List.of(new ItemStack(first), new ItemStack(second),
                new ItemStack(third), ItemStack.EMPTY));
        var key = ResourceKey.create(Registries.RECIPE, id("frenchies", output));
        var recipe = h.getLevel().getServer().getRecipeManager().byKey(key).orElseThrow().value();
        h.assertTrue(recipe instanceof CraftingRecipe crafting && crafting.matches(input, h.getLevel())
                        && ItemStack.matches(crafting.assemble(input), new ItemStack(item("frenchies", output), 4)),
                "The " + output + " recipe did not craft four treats from the expected ingredients");
    }

    static void feeding(GameTestHelper h) {
        var owner = CompanionTravelTests.player(h, 4.5, 4.5);
        var visitor = CompanionTravelTests.player(h, 6.5, 4.5);
        try {
            var biscuit = item("frenchies", BISCUIT);
            var chicken = item("frenchies", CHICKEN);
            var stew = item("frenchies", STEW);
            var wild = h.spawn(FrenchieRegistry.FRENCHIE.get(), 5, 1, 5);
            owner.setItemInHand(MAIN, namedStack(biscuit, 2));
            var offered = owner.getMainHandItem().copy();
            GameTestPlayers.interact(owner, wild, MAIN);
            h.assertTrue(!wild.isTame() && wild.celebrationBow(1) == 0
                            && ItemStack.matches(owner.getMainHandItem(), offered),
                    "An untamed Frenchie accepted a treat");
            wild.discard();

            for (Item treat : List.of(biscuit, chicken, stew)) {
                var dog = CompanionTravelTests.dog(h, owner);
                dog.sitDown();
                dog.setHealth(dog.getMaxHealth());
                visitor.setItemInHand(MAIN, namedStack(treat, 2));
                var visitorStack = visitor.getMainHandItem().copy();
                GameTestPlayers.interact(visitor, dog, MAIN);
                h.assertTrue(ItemStack.matches(visitor.getMainHandItem(), visitorStack)
                                && dog.celebrationBow(1) == 0 && dog.isOwnedBy(owner) && dog.isOrderedToSit(),
                        "A visitor's treat changed the dog or the visitor's stack");

                owner.getInventory().clearContent();
                InteractionHand hand = treat == biscuit ? MAIN : OFF;
                var reward = namedStack(treat, 2);
                owner.setItemInHand(hand, reward.copy());
                if (hand == OFF) {
                    h.assertTrue(owner.interactOn(dog, MAIN, Vec3.ZERO) == InteractionResult.PASS
                                    && dog.isOrderedToSit() && ItemStack.matches(owner.getOffhandItem(), reward),
                            "The empty main hand blocked the held offhand treat or changed the sit order");
                }
                GameTestPlayers.interact(owner, dog, hand);
                h.assertTrue(ItemStack.matches(owner.getItemInHand(hand), reward.copyWithCount(1))
                                && dog.celebrationBow(1) > 0 && dog.getHealth() == dog.getMaxHealth()
                                && dog.isOrderedToSit() && !dog.isInLove() && !dog.isFood(reward),
                        "The owner could not reward a full-health seated Frenchie without starting breeding");
                h.assertTrue(owner.getInventory().countItem(Items.BOWL) == (treat == stew ? 1 : 0)
                                && bowlDrops(h, owner) == 0,
                        "Survival feeding did not leave exactly the expected bowl count");

                owner.getInventory().clearContent();
                owner.setGameMode(GameType.CREATIVE);
                owner.setItemInHand(hand, reward.copy());
                GameTestPlayers.interact(owner, dog, hand);
                h.assertTrue(ItemStack.matches(owner.getItemInHand(hand), reward)
                                && owner.getInventory().countItem(Items.BOWL) == 0 && bowlDrops(h, owner) == 0,
                        "Creative feeding consumed a treat or produced a bowl");
                owner.setGameMode(GameType.SURVIVAL);
                dog.discard();
            }

            crouchFeeding(h, owner, biscuit);
            var dog = CompanionTravelTests.dog(h, owner);
            owner.getInventory().clearContent();
            owner.setItemInHand(OFF, namedStack(stew, 1));
            GameTestPlayers.interact(owner, dog, OFF);
            h.assertTrue(owner.getOffhandItem().is(Items.BOWL) && owner.getOffhandItem().getCount() == 1
                            && owner.getInventory().countItem(Items.BOWL) == 1 && bowlDrops(h, owner) == 0,
                    "The last stew should replace itself with one bowl in the same hand");

            owner.getInventory().clearContent();
            for (int index = 0; index < Inventory.INVENTORY_SIZE; index++) {
                owner.getInventory().setItem(index, new ItemStack(Items.COBBLESTONE, 64));
            }
            var stacked = namedStack(stew, 2);
            owner.setItemInHand(MAIN, stacked.copy());
            GameTestPlayers.interact(owner, dog, MAIN);
            h.assertTrue(ItemStack.matches(owner.getMainHandItem(), stacked.copyWithCount(1))
                            && owner.getInventory().countItem(Items.BOWL) == 0 && bowlDrops(h, owner) == 1,
                    "With every slot occupied, a stacked stew must consume one serving and drop one bowl");
            h.assertTrue(!dog.isOrderedToSit() && !dog.isInLove(),
                    "Feeding changed a following dog's orders or breeding state");
            h.succeed();
        } finally {
            CompanionTravelTests.disconnect(visitor, owner);
        }
    }

    private static void crouchFeeding(GameTestHelper h, ServerPlayer owner, Item treat) {
        for (boolean wearingPack : List.of(false, true)) {
            owner.getInventory().clearContent();
            var frontpack = wearingPack ? new ItemStack(FrenchieRegistry.FRONT_PACK.get()) : ItemStack.EMPTY;
            owner.setItemSlot(EquipmentSlot.CHEST, frontpack);
            for (var hand : List.of(MAIN, OFF)) {
                var dog = CompanionTravelTests.dog(h, owner);
                dog.setAge(0);
                dog.sitDown();
                var reward = namedStack(treat, 2);
                owner.setItemInHand(hand, reward.copy());
                owner.setShiftKeyDown(true);
                if (hand == OFF) {
                    h.assertTrue(dog.canOwnerInteract(owner), "The owner must be able to open the dog's menu");
                    h.assertTrue(GameTestPlayers.interact(owner, dog, MAIN).consumesAction()
                                    && ItemStack.matches(owner.getOffhandItem(), reward)
                                    && dog.celebrationBow(1) == 0 && dog.isOrderedToSit()
                                    && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                            "A crouched empty main hand must take the owner-menu path without feeding or carrying the dog");

                    owner.setShiftKeyDown(false);
                    h.assertTrue(GameTestPlayers.interact(owner, dog, MAIN) == InteractionResult.PASS
                                    && ItemStack.matches(owner.getOffhandItem(), reward)
                                    && dog.celebrationBow(1) == 0 && dog.isOrderedToSit(),
                            "A standing empty main hand must pass to the offhand treat without changing the sit order");
                }
                GameTestPlayers.interact(owner, dog, hand);
                h.assertTrue(dog.isAlive() && h.getLevel().getEntity(dog.getUUID()) == dog && dog.isOrderedToSit()
                                && dog.celebrationBow(1) > 0 && ItemStack.matches(owner.getItemInHand(hand), reward.copyWithCount(1))
                                && ItemStack.matches(owner.getItemBySlot(EquipmentSlot.CHEST), frontpack)
                                && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                        "Feeding must use exactly one treat without picking up the dog or changing its sit order"
                                + " (hand=" + hand + ", wearing pack=" + wearingPack + ")");
                owner.setItemInHand(hand, ItemStack.EMPTY);
                dog.discard();
            }
        }
        owner.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        owner.setShiftKeyDown(false);
    }

    static void cooking(GameTestHelper h) {
        var block = BuiltInRegistries.BLOCK.getOptional(id("farmersdelight", "cooking_pot")).orElseThrow();
        var stew = item("frenchies", STEW);
        var cook = CompanionTravelTests.player(h, 5.5, 4.5);
        disconnectAfterTest(h, cook);
        h.setBlock(POT.below(), Blocks.STONE);
        h.setBlock(POT, block);
        h.useBlock(POT, cook);
        var menu = cook.containerMenu;
        h.assertTrue(menu != cook.inventoryMenu, "Using the real Cooking Pot did not open its menu");

        var ingredients = List.of(Items.COOKED_BEEF, Items.CARROT, Items.POTATO);
        for (int i = 0; i < ingredients.size(); i++) {
            var stack = new ItemStack(ingredients.get(i), 2);
            moveIntoPot(h, menu, cook, i, stack);
            h.assertTrue(ItemStack.matches(menu.getSlot(i).getItem(), stack),
                    "The pot did not receive both ingredients from the player's inventory");
        }
        h.startSequence()
                .thenExecuteAfter(30, () -> {
                    h.assertTrue(menu.getSlot(MEAL).getItem().isEmpty() && menu.getSlot(SERVING).getItem().isEmpty(),
                            "An unheated pot produced food");
                    for (int i = 0; i < ingredients.size(); i++) {
                        h.assertTrue(ItemStack.matches(menu.getSlot(i).getItem(), new ItemStack(ingredients.get(i), 2)),
                                "The unheated pot consumed ingredients");
                    }
                    h.setBlock(POT.below(), Blocks.CAMPFIRE);
                })
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(menu.getSlot(MEAL).getItem(), new ItemStack(stew, 2)),
                        "The heated Farmer's Delight pot did not cook two stew servings"))
                .thenExecute(() -> {
                    for (int i = 0; i < MEAL; i++) {
                        h.assertTrue(menu.getSlot(i).getItem().isEmpty(), "The pot retained a cooked ingredient");
                    }
                    h.assertTrue(menu.getSlot(SERVING).getItem().isEmpty() && cook.getInventory().countItem(stew) == 0,
                            "Unplated stew escaped the pot before a bowl was supplied");
                    moveIntoPot(h, menu, cook, 0, new ItemStack(Items.BOWL));
                    h.assertTrue(ItemStack.matches(menu.getSlot(BOWL).getItem(), new ItemStack(Items.BOWL)),
                            "The pot did not receive the bowl in its serving slot");
                })
                .thenWaitUntil(() -> h.assertTrue(ItemStack.matches(menu.getSlot(SERVING).getItem(), new ItemStack(stew)),
                        "The pot did not plate the stew in the supplied bowl"))
                .thenExecute(() -> {
                    menu.quickMoveStack(cook, SERVING);
                    h.assertTrue(cook.getInventory().countItem(stew) == 1 && cook.getInventory().countItem(Items.BOWL) == 0
                                    && menu.getSlot(SERVING).getItem().isEmpty() && menu.getSlot(BOWL).getItem().isEmpty()
                                    && ItemStack.matches(menu.getSlot(MEAL).getItem(), new ItemStack(stew)),
                            "Collecting the output should consume one bowl and leave the second meal in the pot");
                    cook.closeContainer();
                    cook.setItemInHand(MAIN, new ItemStack(Items.BOWL));
                    h.useBlock(POT, cook);
                    h.assertTrue(cook.getInventory().countItem(stew) == 2 && cook.getInventory().countItem(Items.BOWL) == 0
                                    && menu.getSlot(MEAL).getItem().isEmpty() && menu.getSlot(SERVING).getItem().isEmpty(),
                            "Using a bowl directly should serve the second stew exactly once and empty the pot");
                    var dog = h.spawn(FrenchieRegistry.FRENCHIE.get(), 4, 1, 5);
                    dog.tame(cook);
                    var inventory = cook.getInventory();
                    int servingSlot = inventory.findSlotMatchingItem(new ItemStack(stew));
                    h.assertTrue(servingSlot >= 0, "The cook could not find either serving in their inventory");
                    cook.setItemInHand(OFF, inventory.removeItem(servingSlot, 1));
                    GameTestPlayers.interact(cook, dog, OFF);
                    h.assertTrue(cook.getOffhandItem().is(Items.BOWL) && inventory.countItem(Items.BOWL) == 1
                                    && inventory.countItem(stew) == 1
                                    && dog.celebrationBow(1) > 0,
                            "Cooked stew did not feed the Frenchie and return its bowl");
                }).thenSucceed();
    }

    private static void moveIntoPot(GameTestHelper h, AbstractContainerMenu menu, ServerPlayer player, int slot, ItemStack stack) {
        player.getInventory().setItem(FIRST_PLAYER_SLOT + slot, stack.copy());
        h.assertTrue(ItemStack.matches(menu.quickMoveStack(player, FIRST_PLAYER_SLOT + slot), stack)
                        && player.getInventory().getItem(FIRST_PLAYER_SLOT + slot).isEmpty(),
                "Shift-click did not transfer the " + stack.getHoverName().getString() + " into the pot");
    }

    private static void disconnectAfterTest(GameTestHelper h, ServerPlayer player) {
        h.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { CompanionTravelTests.disconnect(player); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { CompanionTravelTests.disconnect(player); }
        });
    }

    private static int bowlDrops(GameTestHelper h, ServerPlayer player) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(5),
                item -> item.getItem().is(Items.BOWL)).stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    private static ItemStack namedStack(Item treat, int count) {
        var stack = new ItemStack(treat, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Training batch"));
        return stack;
    }

    private static Item item(String namespace, String path) {
        return BuiltInRegistries.ITEM.getOptional(id(namespace, path)).orElseThrow();
    }

    private static Identifier id(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }
}
