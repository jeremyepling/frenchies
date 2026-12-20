package net.j40climb.frenchies.test;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.function.BiConsumer;
//? if neoforge && <26.3 {
import tld.unknown.baubles.api.BaubleType;
//? if <26.1 {
/*import tld.unknown.baubles.Registries;
*///?} else {
import tld.unknown.baubles.api.Baubles;
//?}
//?}
//? if neoforge {
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
//?}

/** Real accessory slots shared by the headless and scripted front-pack cases. */
public final class AccessorySlots {
    public interface Slot {
        ItemStack get(Player player);
        void set(Player player, ItemStack stack);
    }

    private static boolean loaded(String id) {
        //? if neoforge {
        return net.neoforged.fml.ModList.get().isLoaded(id);
        //?} else {
        /*return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id);
        *///?}
    }

    public static void installed(BiConsumer<String, Slot> add) {
        //? if neoforge {
        if (loaded("curios")) add.accept("curios", new CuriosBody());
        //?}
        //? if neoforge && <26.3 {
        if (loaded("baubles")) add.accept("baubles", new BaublesBody());
        //?}
        //? if fabric && <26.1 {
        /*if (loaded("trinkets")) add.accept("trinkets", new LegacyCape());
        *///?}
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new IllegalStateException(message);
    }

    //? if fabric && <26.1 {
    /*private static final class LegacyCape implements Slot {
        private dev.emi.trinkets.api.TrinketInventory cape(Player p) {
            var group = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(p).orElseThrow().getInventory().get("chest");
            require(group != null && group.containsKey("cape"), "Missing legacy Trinkets chest/cape");
            return group.get("cape");
        }

        public ItemStack get(Player p) { return cape(p).getItem(0); }

        public void set(Player p, ItemStack stack) {
            var inventory = cape(p);
            require(stack.isEmpty() || dev.emi.trinkets.TrinketSlot.canInsert(stack,
                    new dev.emi.trinkets.api.SlotReference(inventory, 0), p), "Trinkets Cape rejected the front pack");
            inventory.setItem(0, stack);
            inventory.setChanged();
        }
    }
    *///?}

    //? if neoforge {
    private static final class CuriosBody implements Slot {
        public ItemStack get(Player p) {
            var inventory = CuriosApi.getCuriosInventoryOrNull(p);
            return inventory == null ? ItemStack.EMPTY : inventory.findCurio("body", 0).map(r -> r.stack()).orElse(ItemStack.EMPTY);
        }
        public void set(Player p, ItemStack stack) {
            var inventory = CuriosApi.getCuriosInventoryOrNull(p);
            require(inventory != null && (stack.isEmpty() || CuriosApi.isStackValid(new SlotContext("body", p, 0, false, true), stack)), "Curios Body rejected the front pack");
            inventory.setEquippedCurio("body", 0, stack);
        }
    }

    //?}

    //? if neoforge && <26.3 {
    private static final class BaublesBody implements Slot {
        private static tld.unknown.baubles.api.IBaublesHolder inventory(Player p) {
            //? if <26.1 {
            /*return p.getData(Registries.ATTACHMENT_BAUBLES);
            *///?} else {
            return Baubles.API.getBaublesInventory(p);
            //?}
        }

        public ItemStack get(Player p) { return inventory(p).getBaubleInSlot(BaubleType.BODY); }
        public void set(Player p, ItemStack stack) {
            require((stack.isEmpty() || BaubleType.BODY.isItemValid(stack))
                    && inventory(p).setBaubleInSlot(BaubleType.BODY, stack), "Baubles Body rejected the slot change");
        }
    }

    //?}
}
