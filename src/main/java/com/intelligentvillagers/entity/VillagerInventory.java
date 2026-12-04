
package com.intelligentvillagers.entity;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

public class VillagerInventory {

    private final SimpleContainer inventory;

    public VillagerInventory() {
        this.inventory = new SimpleContainer(9);
    }

    public boolean addItem(ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty()) {
            return true;
        }

        ItemStack remaining = inventory.addItem(itemStack.copy());

        return remaining.isEmpty();
    }

    // Comprobar si cabe un objeto específico.
    public boolean hasSpaceFor(ItemStack itemStack) {

        if (itemStack == null || itemStack.isEmpty()) {
            return true;
        }

        SimpleContainer simulation =
                new SimpleContainer(inventory.getContainerSize());

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            simulation.setItem(
                    i,
                    inventory.getItem(i).copy()
            );
        }

        ItemStack remaining = simulation.addItem(itemStack.copy());

        return remaining.isEmpty();
    }

    // Comprobar si todos los espacios están completamente ocupados.
    public boolean isFull() {

        for (int i = 0; i < inventory.getContainerSize(); i++) {

            ItemStack stack = inventory.getItem(i);

            if (stack.isEmpty()) {
                return false;
            }

            if (stack.getCount() < stack.getMaxStackSize()) {
                return false;
            }
        }

        return true;
    }

    public int getFreeSlots() {

        int freeSlots = 0;

        for (int i = 0; i < inventory.getContainerSize(); i++) {

            if (inventory.getItem(i).isEmpty()) {
                freeSlots++;
            }
        }

        return freeSlots;
    }

    public SimpleContainer getInventory() {
        return inventory;
    }

    public void clear() {
        inventory.clearContent();
    }
    public boolean shouldDepositResources() {
        int occupiedSlots = 0;

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (!inventory.getItem(i).isEmpty()) {
                occupiedSlots++;
            }
        }

        return occupiedSlots >= 7;
    }
}