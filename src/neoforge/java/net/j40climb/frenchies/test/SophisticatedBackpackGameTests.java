package net.j40climb.frenchies.test;

import com.mojang.authlib.GameProfile;
import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.owner.OwnerMenu;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEvents;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.handling.MainThreadPayloadHandler;
import net.neoforged.neoforge.network.handling.ServerPayloadContext;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackSettingsContainerMenu;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackOpenPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncContainerClientDataPayload;
import net.p3pp3rf1y.sophisticatedcore.settings.memory.MemorySettingsCategory;

import java.util.UUID;

final class SophisticatedBackpackGameTests {
    private static final InteractionHand MAIN = InteractionHand.MAIN_HAND;
    private static final InteractionHand OFF = InteractionHand.OFF_HAND;
    private static final int MAIN_COLOR = 0x305F93;
    private static final int ACCENT_COLOR = 0xD5A05A;

    static void custody(GameTestHelper h) {
        var owner = player(h, "BackpackOwner", 5.5);
        var visitor = player(h, "BackpackVisitor", 6.5);
        try {
            var dog = dog(h, owner);
            var pack = packedBag();
            var spare = new ItemStack(ModItems.IRON_BACKPACK.get());
            visitor.setItemInHand(MAIN, spare.copy());
            click(visitor, dog, MAIN);
            h.assertTrue(dog.backpack().wornStack().isEmpty() && ItemStack.matches(visitor.getMainHandItem(), spare),
                    "A visitor equipped a backpack on a dog they do not own");

            equip(h, owner, dog, pack, MAIN);
            owner.setItemInHand(OFF, spare.copy());
            click(owner, dog, OFF);
            h.assertTrue(ItemStack.matches(owner.getOffhandItem(), spare), "Repeated equip consumed the spare pack");
            pack.assertExact(h, dog.backpack().wornStack());
            click(visitor, dog, MAIN);
            visitor.setItemInHand(MAIN, ItemStack.EMPTY);
            visitor.setShiftKeyDown(true);
            click(visitor, dog, MAIN);
            h.assertTrue(visitor.containerMenu == visitor.inventoryMenu, "A visitor opened the owner's pack");
            visitor.setItemInHand(MAIN, shears());
            click(visitor, dog, MAIN);
            h.assertTrue(ItemStack.matches(visitor.getMainHandItem(), shears()), "A visitor's shears were changed");
            pack.assertExact(h, dog.backpack().wornStack());

            var inventory = owner.getInventory();
            inventory.clearContent();
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                inventory.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            owner.setItemInHand(MAIN, shears());
            owner.setShiftKeyDown(true);
            click(owner, dog, MAIN);
            pack.assertExact(h, dog.backpack().wornStack());
            h.assertTrue(inventory.countItem(pack.stack.getItem()) == 0 && drops(h, dog, pack).isEmpty()
                            && ItemStack.matches(owner.getMainHandItem(), shears()),
                    "Full-inventory removal changed custody, damage or ground drops");

            owner.setItemInHand(MAIN, ItemStack.EMPTY);
            OwnerMenu.perform(owner, dog, OwnerMenu.Action.REMOVE_BACKPACK);
            h.assertTrue(dog.backpack().wornStack().isEmpty() && dog.backpackAppearance().isEmpty()
                            && inventory.countItem(pack.stack.getItem()) == 1 && drops(h, dog, pack).isEmpty(),
                    "Menu removal should return exactly one pack in the free inventory slot");
            pack.assertExact(h, owner.getMainHandItem());

            var returned = owner.getMainHandItem().copy();
            owner.setItemInHand(MAIN, ItemStack.EMPTY);
            owner.setShiftKeyDown(false);
            owner.setGameMode(GameType.CREATIVE);
            owner.setItemInHand(OFF, returned);
            click(owner, dog, OFF);
            h.assertTrue(owner.getOffhandItem().isEmpty() && inventory.countItem(pack.stack.getItem()) == 0,
                    "Creative equipping duplicated the backpack");
            pack.assertExact(h, dog.backpack().wornStack());
            h.succeed();
        } finally {
            CompanionTravelTests.disconnect(visitor, owner);
        }
    }

    static void menu(GameTestHelper h) {
        var owner = player(h, "BackpackMenu", 5.5);
        try {
            var dog = dog(h, owner);
            var pack = packedBag();
            equip(h, owner, dog, pack, MAIN);
            var open = open(h, owner, dog);
            h.assertTrue(open.stillValid(owner) && open.getStorageWrapper().getContentsUuid().orElseThrow().equals(pack.id)
                            && ItemStack.matches(open.getSlot(0).getItem(), pack.contents)
                            && ItemStack.matches(open.getStorageWrapper().getUpgradeHandler().getStackInSlot(0), pack.upgrade),
                    "The native menu opened a different backpack's contents");

            var note = named(new ItemStack(Items.PAPER), "Trail notes");
            owner.getInventory().setItem(9, note.copy());
            open.setCarried(owner.getInventory().removeItem(9, 1));
            open.clicked(1, 0, ContainerInput.PICKUP, owner);
            h.assertTrue(open.getCarried().isEmpty() && owner.getInventory().countItem(Items.PAPER) == 0
                            && ItemStack.matches(open.getSlot(1).getItem(), note),
                    "A native slot click did not transfer the named paper into the pack exactly once");

            var settingsAction = new CompoundTag();
            settingsAction.putString("action", "openSettings");
            settings(owner, settingsAction);
            h.assertTrue(owner.containerMenu instanceof BackpackSettingsContainerMenu
                            && owner.containerMenu.stillValid(owner),
                    "Opening the provider's Settings screen lost the dog backpack");
            var remember = new CompoundTag();
            remember.putString("categoryName", MemorySettingsCategory.NAME);
            remember.putInt("selectSlot", 1);
            settings(owner, remember);
            h.assertTrue(memory(dog).isSlotSelected(1), "The provider Settings menu could not remember this pack's slot");
            receive(owner, new BackpackOpenPayload(), BackpackOpenPayload::handlePayload);
            h.assertTrue(owner.containerMenu instanceof BackpackContainer, "Going back from Settings did not reopen the backpack");
            var reopened = (BackpackContainer) owner.containerMenu;
            h.assertTrue(ItemStack.matches(reopened.getSlot(1).getItem(), note) && memory(dog).isSlotSelected(1),
                    "The reopened inventory lost the edited contents or settings");
            owner.closeContainer();
            h.assertTrue(owner.containerMenu == owner.inventoryMenu, "Closing the native inventory did not return to the player menu");
            reopened = open(h, owner, dog);
            h.assertTrue(ItemStack.matches(reopened.getSlot(1).getItem(), note), "Reopening after closing lost the paper");

            owner.snapTo(h.absoluteVec(new Vec3(15.5, 1, 15.5)), 0, 0);
            h.assertTrue(!reopened.stillValid(owner), "The backpack menu remained valid outside entity interaction range");
            settings(owner, settingsAction);
            h.assertTrue(owner.containerMenu == owner.inventoryMenu && memory(dog).isSlotSelected(1),
                    "An out-of-range settings action opened the menu or edited the backpack");
            // Exercise the same packet against a live menu that became invalid after opening.
            owner.snapTo(h.absoluteVec(new Vec3(5.5, 1, 4.5)), 0, 0);
            reopened = open(h, owner, dog);
            h.assertTrue(reopened.stillValid(owner), "The recovery control could not reopen the pack in range");
            owner.snapTo(h.absoluteVec(new Vec3(15.5, 1, 15.5)), 0, 0);
            receive(owner, new BackpackOpenPayload(), BackpackOpenPayload::handlePayload);
            h.assertTrue(owner.containerMenu == owner.inventoryMenu && memory(dog).isSlotSelected(1),
                    "An out-of-range reopen left the native menu open");
            var stored = BackpackWrapper.fromStack(dog.backpack().wornStack());
            h.assertTrue(stored.getContentsUuid().orElseThrow().equals(pack.id)
                            && ItemStack.matches(stored.getInventoryHandler().getStackInSlot(1), note),
                    "An out-of-range reopen changed the pack identity or named contents");
            owner.snapTo(h.absoluteVec(new Vec3(5.5, 1, 4.5)), 0, 0);
            reopened = open(h, owner, dog);
            h.assertTrue(reopened.stillValid(owner) && ItemStack.matches(reopened.getSlot(1).getItem(), note),
                    "Returning to range could not reopen the same pack");
            pack.assertExact(h, dog.backpack().wornStack());
            h.succeed();
        } finally {
            CompanionTravelTests.disconnect(owner);
        }
    }

    static void persistence(GameTestHelper h) {
        var owner = player(h, "BackpackCarry", 5.5);
        try {
            var dog = dog(h, owner);
            var id = dog.getUUID();
            var pack = packedBag();
            equip(h, owner, dog, pack, MAIN);
            var loaded = CompanionTravelTests.reload(h, dog);
            pack.assertExact(h, loaded.backpack().wornStack());
            h.assertTrue(loaded.isOwnedBy(owner) && !loaded.backpackAppearance().isEmpty() && dog.isRemoved(),
                    "Loading the saved dog lost the backpack appearance, owner or entity identity");

            // Simulate a missing provider and a subsequent restart with that item ID restored.
            var saved = CompanionNbt.save(loaded);
            var stored = (CompoundTag) saved.get("FrenchieBackpack");
            var originalId = stored.get("id").copy();
            stored.putString("id", "absent_provider:gold_backpack");
            var unavailable = CompanionTravelTests.reload(h, loaded, saved);
            var spare = new ItemStack(ModItems.IRON_BACKPACK.get());
            owner.setItemInHand(MAIN, spare.copy());
            click(owner, unavailable, MAIN);
            var resaved = CompanionNbt.save(unavailable);
            h.assertTrue(!unavailable.backpack().available() && unavailable.backpackAppearance().isEmpty()
                            && ItemStack.matches(owner.getMainHandItem(), spare)
                            && stored.equals(resaved.get("FrenchieBackpack")),
                    "A new pack replaced an unresolved backpack or resaving changed the stored data");
            owner.setItemInHand(MAIN, ItemStack.EMPTY);
            ((CompoundTag) resaved.get("FrenchieBackpack")).put("id", originalId);
            loaded = CompanionTravelTests.reload(h, unavailable, resaved);
            pack.assertExact(h, loaded.backpack().wornStack());

            owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(FrenchieRegistry.FRONT_PACK.get()));
            owner.setShiftKeyDown(true);
            click(owner, loaded, MAIN);
            OwnerMenu.perform(owner, loaded, OwnerMenu.Action.CARRY);
            h.assertTrue(FrontpackAttachments.pack(owner).hasCarriedFrenchie() && h.getLevel().getEntity(id) == null
                            && owner.getInventory().countItem(pack.stack.getItem()) == 0,
                    "Front Pack pickup opened the menu or left another copy of the dog or backpack");
            FrontpackEvents.putDown(owner);
            h.assertTrue(h.getLevel().getEntity(id) instanceof FrenchieEntity
                            && !FrontpackAttachments.pack(owner).hasCarriedFrenchie(),
                    "Front Pack release did not restore the same dog exactly once");
            var freed = (FrenchieEntity) h.getLevel().getEntity(id);
            pack.assertExact(h, freed.backpack().wornStack());

            h.succeed();
        } finally {
            CompanionTravelTests.disconnect(owner);
        }
    }

    static void deathRecovery(GameTestHelper h) {
        var owner = player(h, "BackpackRecovery", 5.5);
        var dog = dog(h, owner);
        var pack = packedBag();
        equip(h, owner, dog, pack, MAIN);
        var id = dog.getUUID();
        var bed = new BlockPos(8, 1, 8);
        h.setBlock(bed, FrenchieRegistry.DOG_BED.get());
        h.assertTrue(dog.assignPetBed(owner, h.absolutePos(bed)), "Backpack dog could not acquire its recovery bed");
        var deathArea = dog.getBoundingBox().inflate(4);
        //? if >=26.1 {
        dog.kill(h.getLevel());
        //?} else {
        /*dog.kill();
        *///?}
        h.startSequence().thenWaitUntil(() -> {
            var live = h.getLevel().getEntity(id);
            h.assertTrue(live instanceof FrenchieEntity back && back.isAlive() && back.isStayingAtPetBed()
                            && h.absolutePos(bed).closerToCenterThan(back.position(), 3),
                    "The original backpack dog did not return alive to bed");
        }).thenExecute(() -> {
            var back = (FrenchieEntity) h.getLevel().getEntity(id);
            pack.assertExact(h, back.backpack().wornStack());
            h.assertTrue(drops(h, back, pack).isEmpty() && h.getLevel().getEntitiesOfClass(ItemEntity.class, deathArea,
                            item -> item.getItem().is(pack.expected.getItem())).isEmpty()
                            && owner.getInventory().countItem(pack.stack.getItem()) == 0,
                    "Bed recovery duplicated the backpack into a drop or owner inventory");
        }).thenExecute(() -> CompanionTravelTests.disconnect(owner)).thenSucceed();
    }

    private static void click(ServerPlayer player, FrenchieEntity dog, InteractionHand hand) {
        GameTestPlayers.interact(player, dog, hand);
    }

    static ServerPlayer player(GameTestHelper h, String name, double x) {
        var level = h.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {};
        GameTestPlayers.join(h, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(h.absoluteVec(new Vec3(x, 1, 4.5)), 0, 0);
        return player;
    }

    private static FrenchieEntity dog(GameTestHelper h, ServerPlayer owner) {
        var dog = CompanionTravelTests.dog(h, owner);
        dog.setAge(0);
        dog.sitDown();
        return dog;
    }

    private static void equip(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog, PackedBag pack, InteractionHand hand) {
        owner.setItemInHand(hand, pack.stack);
        click(owner, dog, hand);
        h.assertTrue(owner.getItemInHand(hand).isEmpty() && owner.getInventory().countItem(pack.stack.getItem()) == 0
                        && ItemStack.matches(dog.backpackAppearance(), pack.expected),
                "The equipped pack must leave the owner's hand and retain its appearance components");
        pack.assertExact(h, dog.backpack().wornStack());
    }

    private static BackpackContainer open(GameTestHelper h, ServerPlayer owner, FrenchieEntity dog) {
        owner.setShiftKeyDown(true);
        click(owner, dog, MAIN);
        OwnerMenu.perform(owner, dog, OwnerMenu.Action.OPEN_BACKPACK);
        h.assertTrue(owner.containerMenu instanceof BackpackContainer && dog.isOrderedToSit(),
                "Crouch-use did not open the native backpack or changed the sit order");
        return (BackpackContainer) owner.containerMenu;
    }

    private static void settings(ServerPlayer player, CompoundTag data) {
        receive(player, new SyncContainerClientDataPayload(data), SyncContainerClientDataPayload::handlePayload);
    }

    private static <T extends CustomPacketPayload> void receive(ServerPlayer player, T payload, IPayloadHandler<T> handler) {
        new MainThreadPayloadHandler<>(handler).handle(payload, new ServerPayloadContext(player.connection, payload.type().id()));
    }

    private static MemorySettingsCategory memory(FrenchieEntity dog) {
        return BackpackWrapper.fromStack(dog.backpack().wornStack()).getSettingsHandler()
                .getTypeCategory(MemorySettingsCategory.class);
    }

    private static java.util.List<ItemEntity> drops(GameTestHelper h, FrenchieEntity dog, PackedBag pack) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, dog.getBoundingBox().inflate(4),
                entity -> entity.getItem().is(pack.expected.getItem()));
    }

    private static ItemStack shears() {
        var stack = named(new ItemStack(Items.SHEARS), "Travel shears");
        stack.setDamageValue(19);
        return stack;
    }

    private static ItemStack named(ItemStack stack, String name) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    static PackedBag packedBag() {
        var stack = named(new ItemStack(ModItems.GOLD_BACKPACK.get()), "Pip's expedition pack");
        var wrapper = BackpackWrapper.fromStack(stack);
        wrapper.setColors(MAIN_COLOR, ACCENT_COLOR);
        var id = UUID.randomUUID();
        wrapper.setContentsUuid(id);
        var contents = named(new ItemStack(Items.AMETHYST_SHARD, 11), "Survey markers");
        var upgrade = new ItemStack(ModItems.PICKUP_UPGRADE.get());
        wrapper.getInventoryHandler().setStackInSlot(0, contents.copy());
        wrapper.getUpgradeHandler().setStackInSlot(0, upgrade.copy());
        return new PackedBag(stack, stack.copy(), id, contents, upgrade);
    }

    record PackedBag(ItemStack stack, ItemStack expected, UUID id, ItemStack contents, ItemStack upgrade) {
        void assertExact(GameTestHelper h, ItemStack actual) {
            h.assertTrue(ItemStack.matches(expected, actual), "The original tier, name or item components changed");
            var wrapper = BackpackWrapper.fromStack(actual);
            h.assertTrue(wrapper.getContentsUuid().orElseThrow().equals(id), "The storage UUID changed");
            // 1.21.1 stores opaque ARGB. ItemStack.matches above also checks the complete dye components.
            h.assertTrue((wrapper.getMainColor() & 0xFFFFFF) == MAIN_COLOR
                            && (wrapper.getAccentColor() & 0xFFFFFF) == ACCENT_COLOR, "The dye changed");
            h.assertTrue(ItemStack.matches(wrapper.getInventoryHandler().getStackInSlot(0), contents),
                    "The named contents changed");
            h.assertTrue(ItemStack.matches(wrapper.getUpgradeHandler().getStackInSlot(0), upgrade),
                    "The installed upgrade changed");
        }
    }
}
