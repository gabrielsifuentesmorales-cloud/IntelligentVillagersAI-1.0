
package com.intelligentvillagers.entity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class VillagerInventoryData extends SavedData {

    private static final String DATA_NAME =
            "intelligent_villagers_inventory";

    private final Map<UUID, CompoundTag> inventories =
            new HashMap<>();

    public static VillagerInventoryData get(ServerLevel level) {

        return level.getServer()
                .overworld()
                .getDataStorage()
                .computeIfAbsent(
                        new SavedData.Factory<>(
                                VillagerInventoryData::new,
                                VillagerInventoryData::load,
                                null
                        ),
                        DATA_NAME
                );
    }

    // Guardar el inventario de un aldeano.
    public void saveInventory(
            UUID villagerId,
            SimpleContainer inventory,
            HolderLookup.Provider registries
    ) {

        if (villagerId == null || inventory == null) {
            return;
        }

        CompoundTag inventoryTag = new CompoundTag();

        for (int slot = 0;
             slot < inventory.getContainerSize();
             slot++) {

            ItemStack stack = inventory.getItem(slot);

            if (!stack.isEmpty()) {
                inventoryTag.put(
                        "Slot" + slot,
                        stack.save(registries)
                );
            }
        }

        inventories.put(villagerId, inventoryTag);
        setDirty();
    }

    // Recuperar el inventario de un aldeano.
    public void loadInventory(
            UUID villagerId,
            SimpleContainer inventory,
            HolderLookup.Provider registries
    ) {

        if (villagerId == null || inventory == null) {
            return;
        }

        inventory.clearContent();

        CompoundTag inventoryTag = inventories.get(villagerId);

        if (inventoryTag == null) {
            return;
        }

        for (int slot = 0;
             slot < inventory.getContainerSize();
             slot++) {

            String key = "Slot" + slot;

            if (!inventoryTag.contains(key)) {
                continue;
            }

            Optional<ItemStack> stack = ItemStack.parse(
                    registries,
                    inventoryTag.getCompound(key)
            );

            if (stack.isPresent()) {
                inventory.setItem(slot, stack.get());
            }
        }
    }

    public static VillagerInventoryData load(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {

        VillagerInventoryData data =
                new VillagerInventoryData();

        CompoundTag savedInventories =
                tag.getCompound("VillagerInventories");

        for (String key : savedInventories.getAllKeys()) {

            try {
                UUID villagerId = UUID.fromString(key);

                data.inventories.put(
                        villagerId,
                        savedInventories.getCompound(key).copy()
                );

            } catch (IllegalArgumentException ignored) {
                // Ignorar identificadores inválidos.
            }
        }

        return data;
    }

    @Override
    public CompoundTag save(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {

        CompoundTag savedInventories = new CompoundTag();

        for (Map.Entry<UUID, CompoundTag> entry
                : inventories.entrySet()) {

            savedInventories.put(
                    entry.getKey().toString(),
                    entry.getValue().copy()
            );
        }

        tag.put("VillagerInventories", savedInventories);

        return tag;
    }
}
