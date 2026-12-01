package net.j40climb.frenchies.playtest;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.test.FrenchiePen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackScreen;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackSettingsScreen;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

import java.util.List;
import java.util.Set;
import java.util.UUID;

final class BackpackPlaytest {
    private static final int BLUE = 0x305F93;
    private static final int AMBER = 0xD5A05A;
    private static final Component PACK_NAME = Component.literal("Pip's expedition pack");

    static void steps(Playtest t, int phase) {
        Playtest.require(phase == 1, "The backpack capture runs in one session");
        int[] id = new int[1];
        t.server("Prepare the pen, Pip, and a dyed gold travel pack", owner -> {
            var level = owner.level().getServer().overworld();
            var server = level.getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
            level.getServer().setWeatherParameters(6000, 0, false, false);
            FrenchiePen.place(level, new BlockPos(-3, 200, -6));
            owner.teleportTo(level, 2.25, 201, 1.75, Set.of(), 125, 20, true);
            owner.setGameMode(GameType.SURVIVAL);
            owner.getInventory().clearContent();
            var dog = FrenchieRegistry.FRENCHIE.get().spawn(level, new BlockPos(0, 201, 0), EntitySpawnReason.COMMAND);
            Playtest.require(dog != null, "Could not spawn the camera subject");
            dog.tame(owner);
            dog.setCustomName(Component.literal("Pip"));
            dog.setNoAi(true);
            dog.setYRot(180);
            dog.setYHeadRot(180);
            dog.setYBodyRot(180);
            id[0] = dog.getId();
            var stack = new ItemStack(ModItems.GOLD_BACKPACK.get());
            stack.set(DataComponents.CUSTOM_NAME, PACK_NAME);
            var wrapper = BackpackWrapper.fromStack(stack);
            wrapper.setColors(BLUE, AMBER);
            wrapper.setContentsUuid(UUID.randomUUID());
            wrapper.getInventoryHandler().setStackInSlot(0, new ItemStack(Items.AMETHYST_SHARD, 11));
            wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.PICKUP_UPGRADE.get()));
            owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        });
        t.awaitClient("Wait for the owner to hold the gold pack", mc -> mc.player.getMainHandItem().is(ModItems.GOLD_BACKPACK.get()));
        clickDog(t, id, false);
        t.awaitClient("Verify the tracked dog wears the blue-and-amber pack", mc -> {
            if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)) return false;
            var appearance = dog.backpackAppearance();
            if (!appearance.is(ModItems.GOLD_BACKPACK.get())) return false;
            var wrapper = BackpackWrapper.fromStack(appearance);
            return PACK_NAME.equals(appearance.getHoverName()) && wrapper.getMainColor() == BLUE
                    && wrapper.getAccentColor() == AMBER && mc.player.getMainHandItem().isEmpty();
        });
        t.screenshot("backpack-worn-rear-three-quarter", mc -> aim(mc, id[0]));

        clickDog(t, id, true);
        t.awaitClient("Wait for the named native backpack screen to show the eleven amethyst shards", mc ->
                mc.screen instanceof BackpackScreen screen && PACK_NAME.equals(screen.getTitle())
                        && screen.getMenu().getSlot(0).getItem().is(Items.AMETHYST_SHARD)
                        && screen.getMenu().getSlot(0).getItem().getCount() == 11);
        t.screenshot("backpack-native-inventory");
        t.client("Open the provider's Settings screen", mc -> ((BackpackScreen) mc.screen).getMenu().openSettings());
        t.awaitClient("Wait for the provider's Settings screen", mc -> mc.screen instanceof BackpackSettingsScreen);
        t.screenshot("backpack-native-settings");
        t.client("Use the provider's back action", mc -> mc.screen.onClose());
        t.awaitClient("Verify that Back returns to Pip's pack", mc ->
                mc.screen instanceof BackpackScreen screen && PACK_NAME.equals(screen.getTitle()));
        t.client("Close Pip's pack and release the crouch key", mc -> {
            mc.player.closeContainer();
            mc.options.keyShift.setDown(false);
        });
        t.awaitClient("Verify the dog remains equipped after closing", mc -> mc.screen == null
                && mc.level.getEntity(id[0]) instanceof FrenchieEntity dog
                && dog.backpackAppearance().is(ModItems.GOLD_BACKPACK.get()));

        for (var tier : List.of(new Tier("iron", ModItems.IRON_BACKPACK.get(), 0x963C46, 0xD4D7DD),
                new Tier("diamond", ModItems.DIAMOND_BACKPACK.get(), 0x286B50, 0x53C9BC))) {
            t.server("Give the owner shears to swap to the " + tier.name + " tier",
                    owner -> owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS)));
            t.awaitClient("Wait for shears", mc -> mc.player.getMainHandItem().is(Items.SHEARS));
            clickDog(t, id, true);
            t.awaitClient("Wait for the previous backpack to come off", mc ->
                    mc.level.getEntity(id[0]) instanceof FrenchieEntity dog && dog.backpackAppearance().isEmpty());
            t.server("Give the owner the dyed " + tier.name + " backpack", owner -> {
                var pack = new ItemStack(tier.item);
                BackpackWrapper.fromStack(pack).setColors(tier.main, tier.accent);
                owner.setItemInHand(InteractionHand.MAIN_HAND, pack);
            });
            t.awaitClient("Wait for the owner to hold the " + tier.name + " backpack",
                    mc -> mc.player.getMainHandItem().is(tier.item));
            clickDog(t, id, false);
            t.awaitClient("Verify the dyed " + tier.name + " backpack reached the dog", mc -> {
                if (!(mc.level.getEntity(id[0]) instanceof FrenchieEntity dog)
                        || !dog.backpackAppearance().is(tier.item)) return false;
                var wrapper = BackpackWrapper.fromStack(dog.backpackAppearance());
                return wrapper.getMainColor() == tier.main && wrapper.getAccentColor() == tier.accent;
            });
            t.screenshot("backpack-worn-" + tier.name + "-rear-three-quarter", mc -> aim(mc, id[0]));
        }
    }

    private static void clickDog(Playtest t, int[] id, boolean crouch) {
        t.client("Set the owner's crouch key", mc -> mc.options.keyShift.setDown(crouch));
        t.awaitClient("Aim at Pip within interaction reach", mc -> aim(mc, id[0])
                && mc.player.isShiftKeyDown() == crouch && mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity().getId() == id[0]);
        t.client("Use the real client interaction key", mc -> KeyMapping.click(mc.options.keyUse.getKey()));
    }

    private static boolean aim(Minecraft mc, int id) {
        if (!(mc.level.getEntity(id) instanceof FrenchieEntity dog)) return false;
        mc.player.lookAt(Anchor.EYES, dog.getEyePosition());
        return true;
    }

    private record Tier(String name, Item item, int main, int accent) {}
}
