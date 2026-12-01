package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class WorkshopPlaytest {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final BlockPos PICKUP = new BlockPos(0, 200, 0);
    private static final BlockPos CHUTE = PICKUP.above(3);
    private static final BlockPos SUPPLY = CHUTE.above();
    private static final BlockPos DEPOT = new BlockPos(9, 201, 0);
    private static final String RESTART_FILE = "workshop-restart.txt";
    private static final int CARGO_COUNT = 11;

    static void steps(Playtest t, int phase) {
        if (phase == 2) {
            reopen(t);
            return;
        }
        Playtest.require(phase == 1, "The workshop fixture requires initial or reopened phase");
        var cargo = new ItemStack[1];
        var dogId = new int[1];
        var rendered = new int[1];
        var restart = new Restart[1];
        t.server("Prepare a chute and depot in the workshop", owner -> {
            var level = prepareStudio(owner, Blocks.SPRUCE_PLANKS);
            cargo[0] = named(new ItemStack(Items.COPPER_INGOT, CARGO_COUNT), "Workshop copper");
            level.setBlockAndUpdate(PICKUP, Blocks.SMOOTH_STONE.defaultBlockState());
            level.setBlockAndUpdate(CHUTE, block("create", "chute").defaultBlockState());
            level.setBlockAndUpdate(SUPPLY, Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(DEPOT, block("create", "depot").defaultBlockState());
            for (var pos : BlockPos.betweenClosed(-1, 201, -1, -1, 203, -1)) {
                level.setBlockAndUpdate(pos, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            }
            level.setBlockAndUpdate(new BlockPos(8, 201, -2), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(10, 201, -2), block("minecraft", "copper_block").defaultBlockState());
        });
        t.awaitClient("Wait for the owner and native depot to load in the workshop", mc ->
                mc.player.position().distanceToSqr(3.5, 201, 2.5) < 4
                        && mc.level.getBlockState(DEPOT).is(block("create", "depot")));
        t.server("Equip the Frenchie and configure its route in the loaded workshop", owner -> {
            var dog = spawn(owner, new BlockPos(1, 201, 1));
            dogId[0] = dog.getId();
            var pack = named(new ItemStack(ModItems.GOLD_BACKPACK.get()), "Workshop travel pack");
            var backpack = BackpackWrapper.fromStack(pack);
            var storage = UUID.randomUUID();
            backpack.setColors(0x38668B, 0xCC9960);
            backpack.setContentsUuid(storage);
            backpack.getInventoryHandler().setStackInSlot(0, markers());
            backpack.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.PICKUP_UPGRADE.get()));
            restart[0] = new Restart(owner.getUUID(), dog.getUUID(), storage, CARGO_COUNT);
            owner.setItemInHand(HAND, pack);
            owner.interactOn(dog, HAND, Vec3.ZERO);
            Playtest.require(owner.getMainHandItem().isEmpty() && dog.backpackAppearance().is(ModItems.GOLD_BACKPACK.get()),
                    "The dog did not accept the real Sophisticated Backpack");
            owner.setItemInHand(HAND, new ItemStack(BuiltInRegistries.ITEM
                    .getOptional(Identifier.fromNamespaceAndPath("create", "wrench")).orElseThrow()));
            owner.setShiftKeyDown(true);
            owner.interactOn(dog, HAND, Vec3.ZERO);
            owner.setShiftKeyDown(false);
            select(owner, PICKUP);
            select(owner, DEPOT);
            owner.interactOn(dog, HAND, Vec3.ZERO);
            Playtest.require(dog.isLogisticsWorking(), "The wrench clicks did not establish the workshop route");
            owner.setItemInHand(HAND, ItemStack.EMPTY);
            owner.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 0, false, false));
        });
        t.awaitClient("Wait for the tracked dog and its backpack", mc -> mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog
                && dog.isLogisticsWorking() && dog.backpackAppearance().is(ModItems.GOLD_BACKPACK.get()));
        t.client("Settle the HUD-free camera over the workshop", mc -> {
            rendered[0] = mc.player.tickCount + 35;
            viewDog(mc, dogId[0]);
        });
        t.awaitClient("Wait for the workshop terrain and render to settle", mc -> {
            viewDog(mc, dogId[0]);
            return mc.player.tickCount >= rendered[0];
        });
        t.server("Feed the marked copper into the native chute", owner ->
                ((ChestBlockEntity) owner.level().getBlockEntity(SUPPLY)).setItem(0, cargo[0].copy()));
        t.awaitServer("Observe the physical stack ejected by Create", owner ->
                owner.level().getEntitiesOfClass(ItemEntity.class, new AABB(PICKUP).inflate(4),
                        e -> ItemStack.matches(e.getItem(), cargo[0])).size() == 1);
        t.awaitClient("Frame the moving dog once the original copper is in its mouth", mc -> {
            if (!(mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog)
                    || !ItemStack.matches(dog.getMouthItem(), cargo[0])) return false;
            viewDog(mc, dogId[0]);
            return dog.isLogisticsWorking() && !dog.backpackAppearance().isEmpty();
        });
        t.screenshot("create-workshop-dog-carrying-copper", mc -> viewDog(mc, dogId[0]));
        for (int i = 0; i < 12; i++) {
            String frame = String.format(java.util.Locale.ROOT, "create-workshop-motion-%02d", i);
            t.client("Time the next workshop frame", mc -> rendered[0] = mc.player.tickCount + 4);
            t.awaitClient("Track Pip through the next render interval", mc -> {
                viewDog(mc, dogId[0]);
                return mc.player.tickCount >= rendered[0];
            });
            t.screenshot(frame, mc -> viewDog(mc, dogId[0]));
        }
        t.awaitServer("Verify the same named copper is in the native depot", owner -> {
            var depot = owner.level().getCapability(Capabilities.Item.BLOCK, DEPOT, Direction.UP);
            return depot != null && depot.getResource(0).matches(cargo[0]) && depot.getAmountAsInt(0) == cargo[0].getCount()
                    && owner.level().getEntity(dogId[0]) instanceof FrenchieEntity dog && dog.logistics().cargo().isEmpty();
        });
        t.awaitClient("Frame the delivered stack on the depot", mc -> {
            var target = Vec3.atCenterOf(DEPOT).add(-0.60, 0, 0);
            AdventureOutfitPlaytest.camera(mc, target.add(-1.7, 0.6, 2.2), target);
            return mc.level.getEntity(dogId[0]) instanceof FrenchieEntity dog && dog.getMouthItem().isEmpty()
                    && dog.position().distanceToSqr(target) < 7;
        });
        t.screenshot("create-workshop-dog-at-depot");

        t.server("Collect the first delivery and close the depot with a temporary block", owner -> {
            var depot = owner.level().getCapability(Capabilities.Item.BLOCK, DEPOT, Direction.UP);
            try (var transaction = Transaction.openRoot()) {
                Playtest.require(depot != null && depot.extract(0, ItemResource.of(cargo[0]), CARGO_COUNT, transaction) == CARGO_COUNT,
                        "Could not collect the completed first delivery");
                transaction.commit();
            }
            Playtest.require(owner.getInventory().add(cargo[0].copy()), "The owner's cleared inventory had no room for the first delivery");
            owner.level().setBlockAndUpdate(DEPOT, Blocks.STONE.defaultBlockState());
            ((ChestBlockEntity) owner.level().getBlockEntity(SUPPLY)).setItem(0, heldCargo(CARGO_COUNT));
        });
        t.awaitServer("Wait for the dog to pick up the second chute delivery and hold it at the blocked destination", owner -> {
            var entity = owner.level().getEntity(dogId[0]);
            if (!(entity instanceof FrenchieEntity dog) || !ItemStack.matches(dog.logistics().cargo(), heldCargo(CARGO_COUNT))) return false;
            verifyBackpack(owner, dog, restart[0].storage());
            return dog.isLogisticsWorking() && owner.level().getBlockState(DEPOT).is(Blocks.STONE)
                    && dog.position().distanceToSqr(Vec3.atCenterOf(DEPOT)) < 6.25
                    && noOtherCargo(owner, heldCargo(CARGO_COUNT));
        });
        t.client("Record both identities and held count before saving", mc -> restart[0].write(mc));
    }

    private static void reopen(Playtest t) {
        var restart = new Restart[1];
        t.client("Load the custody marker in the fresh client process", mc -> restart[0] = Restart.read(mc));
        t.awaitServer("Verify the original owner, dog, active route, exact pack and cargo survived reopening", owner -> {
            var saved = restart[0];
            var entity = owner.level().getEntity(saved.dog());
            if (!(entity instanceof FrenchieEntity dog)) return false;
            Playtest.require(owner.getUUID().equals(saved.owner()) && dog.isOwnedBy(owner) && dog.isLogisticsWorking()
                            && dog.logistics().destination().pos().equals(DEPOT)
                            && owner.level().getBlockState(DEPOT).is(Blocks.STONE)
                            && ItemStack.matches(dog.logistics().cargo(), heldCargo(saved.count()))
                            && noOtherCargo(owner, heldCargo(saved.count())),
                    "The reopened world lost or duplicated the original dog, route, or named cargo");
            verifyBackpack(owner, dog, saved.storage());
            return true;
        });
        t.server("Reopen the native depot so the dog can finish delivery", owner ->
                owner.level().setBlockAndUpdate(DEPOT, block("create", "depot").defaultBlockState()));
        t.awaitServer("Confirm the restarted dog finishes one delivery without losing its backpack", owner -> {
            var saved = restart[0];
            var depot = owner.level().getCapability(Capabilities.Item.BLOCK, DEPOT, Direction.UP);
            var expected = heldCargo(saved.count());
            if (depot == null || !depot.getResource(0).matches(expected) || depot.getAmountAsInt(0) != saved.count()) return false;
            var dog = (FrenchieEntity) owner.level().getEntity(saved.dog());
            Playtest.require(dog != null && dog.logistics().cargo().isEmpty() && noOtherCargo(owner, expected),
                    "The delivery duplicated the original cargo across the dog, ground, supply chest or owner");
            verifyBackpack(owner, dog, saved.storage());
            return true;
        });
    }

    private static boolean noOtherCargo(ServerPlayer owner, ItemStack expected) {
        var level = owner.level();
        var inventory = owner.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (ItemStack.isSameItemSameComponents(inventory.getItem(slot), expected)) return false;
        }
        return ((ChestBlockEntity) level.getBlockEntity(SUPPLY)).getItem(0).isEmpty()
                && level.getEntitiesOfClass(ItemEntity.class, new AABB(PICKUP).inflate(16),
                        remaining -> ItemStack.isSameItemSameComponents(remaining.getItem(), expected)).isEmpty();
    }

    private static void verifyBackpack(ServerPlayer owner, FrenchieEntity dog, UUID storage) {
        var stack = dog.backpack().wornStack();
        Playtest.require(stack.is(ModItems.GOLD_BACKPACK.get()) && stack.getCount() == 1
                        && Component.literal("Workshop travel pack").equals(stack.get(DataComponents.CUSTOM_NAME))
                        && owner.getInventory().countItem(ModItems.GOLD_BACKPACK.get()) == 0,
                "The original named gold backpack was not on the dog");
        var backpack = BackpackWrapper.fromStack(stack);
        Playtest.require(backpack.getContentsUuid().filter(storage::equals).isPresent()
                        && backpack.getMainColor() == 0x38668B && backpack.getAccentColor() == 0xCC9960
                        && ItemStack.matches(backpack.getInventoryHandler().getStackInSlot(0), markers())
                        && ItemStack.matches(backpack.getUpgradeHandler().getStackInSlot(0), new ItemStack(ModItems.PICKUP_UPGRADE.get())),
                "The backpack UUID, dyes, stored markers, or installed upgrade changed");
        Playtest.require(owner.level().getEntities(FrenchieRegistry.FRENCHIE.get(), candidate ->
                        candidate.backpack().wornStack().is(ModItems.GOLD_BACKPACK.get())
                                && BackpackWrapper.fromStack(candidate.backpack().wornStack()).getContentsUuid().filter(storage::equals).isPresent())
                        .size() == 1, "The workshop loaded more than one dog wearing the original backpack");
    }

    private static ItemStack markers() {
        return named(new ItemStack(Items.AMETHYST_SHARD, 7), "Workshop survey markers");
    }

    private static ItemStack heldCargo(int count) {
        return named(new ItemStack(Items.COPPER_INGOT, count), "Restart custody copper");
    }

    private static ItemStack named(ItemStack stack, String name) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private record Restart(UUID owner, UUID dog, UUID storage, int count) {
        void write(Minecraft mc) {
            try {
                Files.write(mc.gameDirectory.toPath().resolve(RESTART_FILE),
                        List.of(owner.toString(), dog.toString(), storage.toString(), Integer.toString(count)));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        static Restart read(Minecraft mc) {
            try {
                var lines = Files.readAllLines(mc.gameDirectory.toPath().resolve(RESTART_FILE));
                return new Restart(UUID.fromString(lines.get(0)), UUID.fromString(lines.get(1)), UUID.fromString(lines.get(2)),
                        Integer.parseInt(lines.get(3)));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    static ServerLevel prepareStudio(ServerPlayer owner, Block floor) {
        var level = owner.level().getServer().overworld();
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
        server.setWeatherParameters(6000, 0, false, false);
        owner.teleportTo(level, 3.5, 201, 2.5, Set.of(), 180, 20, true);
        owner.setGameMode(GameType.SURVIVAL);
        owner.getInventory().clearContent();
        for (var pos : BlockPos.betweenClosed(-3, 200, -4, 13, 200, 5)) {
            boolean border = pos.getX() == -3 || pos.getX() == 13 || pos.getZ() == -4 || pos.getZ() == 5;
            level.setBlockAndUpdate(pos, (border ? Blocks.STONE_BRICKS : floor).defaultBlockState());
        }
        for (var pos : BlockPos.betweenClosed(-3, 201, -4, 13, 203, -4)) {
            level.setBlockAndUpdate(pos, (pos.getY() == 201 ? Blocks.STONE_BRICKS : Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState());
        }
        return level;
    }

    static FrenchieEntity spawn(ServerPlayer owner, BlockPos pos) {
        var dog = FrenchieRegistry.FRENCHIE.get().spawn(owner.level(), pos, EntitySpawnReason.COMMAND);
        Playtest.require(dog != null, "Could not spawn the workshop Frenchie");
        dog.tame(owner);
        dog.setAge(0);
        return dog;
    }

    private static void viewDog(Minecraft mc, int id) {
        if (!(mc.level.getEntity(id) instanceof FrenchieEntity dog)) return;
        var target = dog.position().add(0, 0.30, 0);
        var offset = new Vec3(1.65, 0.95, 2.05);
        AdventureOutfitPlaytest.camera(mc, target.add(offset), target);
    }

    static void select(ServerPlayer owner, BlockPos pos) {
        owner.gameMode.useItemOn(owner, owner.level(), owner.getMainHandItem(), HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    static Block block(String namespace, String path) {
        return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(namespace, path)).orElseThrow();
    }
}
