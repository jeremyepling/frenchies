package net.j40climb.frenchies.common.entity.frenchie.backpack;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.IContextAwareContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackOpenPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SophisticatedMenuProvider;

import java.util.Set;

final class SophisticatedDogBackpack {
    private static final String HANDLER = DogBackpackIntegration.HANDLER;

    private SophisticatedDogBackpack() {}

    static void register() {
        // Keep this single menu slot out of the provider's carried, rendered and automatic upgrade scans.
        PlayerInventoryProvider.get().addPlayerInventoryHandler(HANDLER, player -> Set.of(),
                (player, key) -> 1, SophisticatedDogBackpack::stackFor,
                false, false, false, false);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer owner) closeInvalid(owner);
        });
    }

    static boolean isBackpack(ItemStack stack) {
        return stack.getItem() instanceof BackpackItem;
    }

    static DogBackpack.Colors colors(ItemStack stack) {
        // Read the synced dyes directly. Rendering needs no access to the pack's storage.
        int main = stack.getOrDefault(ModCoreDataComponents.MAIN_COLOR.get(), DogBackpack.Colors.LEATHER.main());
        int accent = stack.getOrDefault(ModCoreDataComponents.ACCENT_COLOR.get(), DogBackpack.Colors.LEATHER.accent());
        return new DogBackpack.Colors(0xFF000000 | main, 0xFF000000 | accent);
    }

    static void open(ServerPlayer owner, FrenchieEntity dog) {
        BackpackContext context = new BackpackContext.Item(HANDLER, dog.backpack().menuKey(), 0);
        owner.openMenu(new SophisticatedMenuProvider((id, inventory, player) -> new BackpackContainer(id, player, context),
                dog.backpack().wornStack().getHoverName(), false)
                //? if <26.4 {
                , buffer -> {
                //?} else {
                /*{
            @Override
            public void writeClientSideData(ServerPlayer player, net.minecraft.world.inventory.AbstractContainerMenu menu,
                                            net.minecraft.network.RegistryFriendlyByteBuf buffer) {
                *///?}
            // The provider may initialize the storage UUID and layout when building the server menu.
            dog.backpack().sync();
            dog.sendBackpackTo(owner);
            context.toBuffer(buffer, owner);
            //? if >=26.4 {
            /*}
            *///?}
        });
    }

    private static ItemStack stackFor(Player player, String key, int slot) {
        int separator = key.indexOf(':');
        if (slot != 0 || separator <= 0) return ItemStack.EMPTY;
        int entityId;
        try {
            entityId = Integer.parseInt(key, 0, separator, 10);
        } catch (NumberFormatException ignored) {
            return ItemStack.EMPTY;
        }
        if (!(player.level().getEntity(entityId) instanceof FrenchieEntity dog)) return ItemStack.EMPTY;
        if (player.level().isClientSide()) return dog.backpackAppearance();
        return dog.backpack().canAccess(player) && key.equals(dog.backpack().menuKey())
                ? dog.backpack().wornStack() : ItemStack.EMPTY;
    }

    private static DogBackpackMenuContext currentContext(Player player) {
        if (player.containerMenu instanceof IContextAwareContainer menu
                && menu.getBackpackContext() instanceof DogBackpackMenuContext context
                && HANDLER.equals(context.frenchies$handler())) return context;
        return null;
    }

    static void close(ServerPlayer owner, FrenchieEntity dog) {
        DogBackpackMenuContext context = currentContext(owner);
        if (context != null && context.frenchies$key().equals(dog.backpack().menuKey())) owner.closeContainer();
    }

    private static boolean closeInvalid(ServerPlayer owner) {
        DogBackpackMenuContext context = currentContext(owner);
        if (context == null || DogBackpackMenuContext.isValid(owner, context.frenchies$key())) return false;
        owner.closeContainer();
        return true;
    }

    static boolean shouldHandle(CustomPacketPayload payload, ServerPlayer player) {
        if (closeInvalid(player)) return false;
        // Only the server-side click may create a root dog context. Provider packets can navigate
        // the established menu (settings and nested backpacks) without naming this handler.
        return !(payload instanceof BackpackOpenPayload open && HANDLER.equals(open.handlerName()));
    }
}
