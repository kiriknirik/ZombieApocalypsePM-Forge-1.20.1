package com.kiriknirik.zombieapocalypsepm.menu;

import com.kiriknirik.zombieapocalypsepm.block.entity.RepairWorkbenchBlockEntity;
import com.kiriknirik.zombieapocalypsepm.item.WeaponDurability;
import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import com.kiriknirik.zombieapocalypsepm.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class RepairWorkbenchMenu extends AbstractContainerMenu {
    private final Container container;

    public RepairWorkbenchMenu(int id, Inventory inventory, RepairWorkbenchBlockEntity blockEntity) {
        this(id, inventory, (Container) blockEntity);
    }

    public RepairWorkbenchMenu(int id, Inventory inventory, FriendlyByteBuf extraData) {
        this(id, inventory, getClientContainer(inventory, extraData));
    }

    private static Container getClientContainer(Inventory inventory, FriendlyByteBuf data) {
        BlockPos pos = data.readBlockPos();
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
        if (blockEntity instanceof RepairWorkbenchBlockEntity workbench) return workbench;
        return new SimpleContainer(3);
    }

    private RepairWorkbenchMenu(int id, Inventory inventory, Container container) {
        super(ModMenus.REPAIR_WORKBENCH.get(), id);
        checkContainerSize(container, 3);
        this.container = container;
        container.startOpen(inventory.player);

        addSlot(new Slot(container, 0, 44, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return WeaponDurability.isWeapon(stack);
            }
        });
        addSlot(new Slot(container, 1, 80, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.WEAPON_PARTS.get());
            }
        });
        addSlot(new Slot(container, 2, 134, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                container.removeItem(0, 1);
                container.removeItem(1, 1);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column,
                        8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
    }

    public static ItemStack createResult(ItemStack weapon, ItemStack parts) {
        if (weapon.isEmpty() || !WeaponDurability.isWeapon(weapon)
                || !weapon.isDamageableItem() || weapon.getDamageValue() <= 0
                || parts.isEmpty() || !parts.is(ModItems.WEAPON_PARTS.get())) {
            return ItemStack.EMPTY;
        }

        ItemStack repaired = weapon.copy();
        int repairAmount = Math.max(1, (int) Math.ceil(weapon.getMaxDamage() * 0.25D));
        repaired.setDamageValue(Math.max(0, weapon.getDamageValue() - repairAmount));
        return repaired;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index == 2) {
            if (!moveItemStackTo(stack, 3, 39, true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (index < 3) {
            if (!moveItemStackTo(stack, 3, 39, true)) return ItemStack.EMPTY;
        } else if (WeaponDurability.isWeapon(stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (stack.is(ModItems.WEAPON_PARTS.get())) {
            if (!moveItemStackTo(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else if (index < 30) {
            if (!moveItemStackTo(stack, 30, 39, false)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(stack, 3, 30, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();

        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }
}
