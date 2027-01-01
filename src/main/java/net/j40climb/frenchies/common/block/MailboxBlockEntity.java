package net.j40climb.frenchies.common.block;

import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
*///?}

import java.util.UUID;

public final class MailboxBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    private static final int[] NO_SLOTS = {};
    private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
    // Only suppress redundant neighbor updates. The inventory remains the source of the signal.
    private boolean lastHasMail;
    private UUID owner;
    private UUID id;

    public MailboxBlockEntity(BlockPos pos, BlockState state) {
        super(FrenchieRegistry.MAILBOX_TYPE.get(), pos, state);
    }

    void claim(ServerLevel level, Player player) {
        owner = player.getUUID();
        id = UUID.randomUUID();
        MailboxDirectory.get(level.getServer()).register(new MailboxDirectory.Address(owner,
                player.getName().getString(), GlobalPos.of(level.dimension(), worldPosition), id));
        setChanged();
    }

    public UUID owner() { return owner; }
    public UUID id() { return id; }

    void unregister() {
        if (owner != null && level instanceof ServerLevel serverLevel)
            MailboxDirectory.get(serverLevel.getServer()).remove(owner, id, GlobalPos.of(level.dimension(), worldPosition));
    }

    public boolean ownedBy(Player player) { return player.getUUID().equals(owner); }

    @Override
    public boolean canOpen(Player player) { return ownedBy(player) && super.canOpen(player); }

    @Override
    public boolean stillValid(Player player) { return ownedBy(player) && super.stillValid(player); }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!(level instanceof ServerLevel server) || isRemoved()) return;
        boolean hasMail = !isEmpty();
        if (lastHasMail == hasMail) return;
        lastHasMail = hasMail;
        server.updateNeighborsAt(worldPosition, getBlockState().getBlock());
    }

    @Override
    public void clearContent() {
        super.clearContent();
        setChanged();
    }

    public boolean deposit(ItemStack bundle) {
        if (bundle.isEmpty() || bundle.getCount() > getMaxStackSize(bundle)) return false;
        for (int slot = 0; slot < items.size(); slot++) {
            if (items.get(slot).isEmpty()) {
                setItem(slot, bundle.copy());
                return true;
            }
        }
        return false;
    }

    @Override
    public int[] getSlotsForFace(Direction face) { return NO_SLOTS; }
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) { return false; }
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) { return false; }
    @Override
    public int getContainerSize() { return 27; }
    @Override
    protected NonNullList<ItemStack> getItems() { return items; }
    @Override
    protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override
    protected Component getDefaultName() { return Component.translatable("block.frenchies.mailbox"); }
    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return ChestMenu.threeRows(id, inventory, this);
    }

    //? if >=26.1 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        unregister();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        owner = input.read("Owner", UUIDUtil.CODEC).orElse(null);
        id = input.read("MailboxId", UUIDUtil.CODEC).orElse(null);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        lastHasMail = !isEmpty();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (owner != null) output.store("Owner", UUIDUtil.CODEC, owner);
        if (id != null) output.store("MailboxId", UUIDUtil.CODEC, id);
        ContainerHelper.saveAllItems(output, items);
    }
    //?} else {
    /*@Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        id = tag.hasUUID("MailboxId") ? tag.getUUID("MailboxId") : null;
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        lastHasMail = !isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) tag.putUUID("Owner", owner);
        if (id != null) tag.putUUID("MailboxId", id);
        ContainerHelper.saveAllItems(tag, items, registries);
    }
    *///?}
}
