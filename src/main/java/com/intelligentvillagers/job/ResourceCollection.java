
package com.intelligentvillagers.job;

import com.intelligentvillagers.entity.VillagerData;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class ResourceCollection {

    private static final double COLLECTION_RADIUS = 5.0;

    public int collectNearbyResources(
            ServerLevel level,
            Villager villager,
            VillagerData data
    ) {

        if (level == null || villager == null || data == null) {
            return 0;
        }

        if (!villager.isAlive() || villager.isRemoved()) {
            return 0;
        }

        // Buscar objetos en un radio de cinco bloques.
        AABB area = villager.getBoundingBox().inflate(COLLECTION_RADIUS);

        List<ItemEntity> items = level.getEntitiesOfClass(
                ItemEntity.class,
                area,
                ItemEntity::isAlive
        );

        int collected = 0;

        for (ItemEntity itemEntity : items) {

            if (data.getVillagerInventory().isFull()) {
                break;
            }

            ItemStack original = itemEntity.getItem();

            if (original.isEmpty()) {
                continue;
            }

            int originalCount = original.getCount();

            // Intentar guardar los objetos en el inventario.
            ItemStack remaining = data.getVillagerInventory()
                    .getInventory()
                    .addItem(original.copy());

            int storedCount = originalCount - remaining.getCount();

            if (storedCount > 0) {

                collected += storedCount;

                if (remaining.isEmpty()) {

                    // Todo el contenido fue almacenado.
                    itemEntity.discard();

                } else {

                    // Mantener en el mundo lo que no cupo.
                    itemEntity.setItem(remaining);
                }
            }
        }

        // Guardar el inventario si se recogieron objetos.
        if (collected > 0) {
            data.saveInventory();

            com.intelligentvillagers.IntelligentVillagers.LOGGER.info(
                    "INVENTARIO ACTUALIZADO: Aldeano {} | Objetos recogidos: {}",
                    villager.getUUID(),
                    collected
            );
        }

        return collected;
    }
}
