
package com.intelligentvillagers.job;

import com.intelligentvillagers.entity.VillagerData;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

public class StorageTransfer {

    private static final double MAX_DISTANCE = 3.0;

    public boolean depositResources(
            ServerLevel level,
            VillagerData data,
            BlockPos chestPosition,
            double villagerX,
            double villagerY,
            double villagerZ
    ) {

        if (level == null || data == null || chestPosition == null) {
            return false;
        }

        double distance = chestPosition.distToCenterSqr(
                villagerX,
                villagerY,
                villagerZ
        );

        if (distance > MAX_DISTANCE * MAX_DISTANCE) {
            return false;
        }

        BlockEntity blockEntity = level.getBlockEntity(chestPosition);

        if (!(blockEntity instanceof ChestBlockEntity chest)) {
            return false;
        }

        Container chestInventory = chest;

        Container villagerInventory =
                data.getVillagerInventory().getInventory();

        boolean deposited = false;

        for (int villagerSlot = 0;
             villagerSlot < villagerInventory.getContainerSize();
             villagerSlot++) {

            ItemStack villagerItem =
                    villagerInventory.getItem(villagerSlot);

            if (villagerItem.isEmpty()) {
                continue;
            }

            // Primero intentar apilar objetos del mismo tipo.
            for (int chestSlot = 0;
                 chestSlot < chestInventory.getContainerSize();
                 chestSlot++) {

                ItemStack chestItem = chestInventory.getItem(chestSlot);

                if (chestItem.isEmpty()) {
                    continue;
                }

                if (!ItemStack.isSameItemSameComponents(
                        chestItem,
                        villagerItem
                )) {
                    continue;
                }

                if (!chestInventory.canPlaceItem(chestSlot, villagerItem)) {
                    continue;
                }

                int space = Math.min(
                        chestItem.getMaxStackSize(),
                        chestInventory.getMaxStackSize()
                ) - chestItem.getCount();

                if (space <= 0) {
                    continue;
                }

                int amount = Math.min(
                        space,
                        villagerItem.getCount()
                );

                chestItem.grow(amount);
                villagerItem.shrink(amount);

                deposited = true;

                if (villagerItem.isEmpty()) {
                    break;
                }
            }

            // Si todavía quedan objetos, utilizar espacios vacíos.
            for (int chestSlot = 0;
                 chestSlot < chestInventory.getContainerSize();
                 chestSlot++) {

                if (villagerItem.isEmpty()) {
                    break;
                }

                if (!chestInventory.getItem(chestSlot).isEmpty()) {
                    continue;
                }

                if (!chestInventory.canPlaceItem(chestSlot, villagerItem)) {
                    continue;
                }

                int amount = Math.min(
                        villagerItem.getCount(),
                        Math.min(
                                chestInventory.getMaxStackSize(),
                                villagerItem.getMaxStackSize()
                        )
                );

                ItemStack transferred = villagerItem.copy();
                transferred.setCount(amount);

                chestInventory.setItem(chestSlot, transferred);

                villagerItem.shrink(amount);

                deposited = true;
            }

            villagerInventory.setItem(
                    villagerSlot,
                    villagerItem
            );
        }

        if (deposited) {
            chestInventory.setChanged();
            villagerInventory.setChanged();

            // Guardar el inventario actualizado del aldeano.
            data.saveInventory();

            com.intelligentvillagers.IntelligentVillagers.LOGGER.info(
                    "INVENTARIO GUARDADO: Recursos depositados en cofre por aldeano {}",
                    data.getVillagerId()
            );
        }

        return deposited;
    }
}
