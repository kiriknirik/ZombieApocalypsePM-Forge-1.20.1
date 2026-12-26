package com.kiriknirik.zombieapocalypsepm.block.entity;

import com.kiriknirik.zombieapocalypsepm.item.WeaponDurability;
import com.kiriknirik.zombieapocalypsepm.menu.RepairWorkbenchMenu;
import com.kiriknirik.zombieapocalypsepm.registry.ModBlockEntities;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class RepairWorkbenchBlockEntity extends BlockEntity implements MenuProvider, Container {
    private final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);

    public RepairWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REPAIR_WORKBENCH.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        updateResult();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.zombieapocalypsepm.repair_workbench");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RepairWorkbenchMenu(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= items.size() || amount <= 0) return ItemStack.EMPTY;
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) {
            if (slot < 2) updateResult();
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= items.size()) return ItemStack.EMPTY;
        ItemStack removed = items.get(slot);
        items.set(slot, ItemStack.EMPTY);
        if (slot < 2) updateResult();
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= items.size()) return;
        if (slot < 2 && !canPlaceItem(slot, stack) && !stack.isEmpty()) return;
        items.set(slot, stack);
        if (slot < 2) updateResult();
        setChanged();
    }

    @Override
    public void setChanged() {
        super.setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == 0) return WeaponDurability.canAcceptForRepair(stack);
        if (slot == 1) return stack.is(ModItems.WEAPON_PARTS.get());
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        for (int slot = 0; slot < items.size(); slot++) items.set(slot, ItemStack.EMPTY);
        setChanged();
        updateResult();
    }

    public void updateResult() {
        items.set(2, RepairWorkbenchMenu.createResult(items.get(0), items.get(1)));
    }

    public void dropContents() {
        if (level == null) return;
        // The output is only a preview. Dropping it with the ingredients would duplicate repairs.
        items.set(2, ItemStack.EMPTY);
        Containers.dropContents(level, worldPosition, this);
    }
}
