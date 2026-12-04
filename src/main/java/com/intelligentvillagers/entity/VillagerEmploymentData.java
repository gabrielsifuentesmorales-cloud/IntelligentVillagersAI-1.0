
package com.intelligentvillagers.entity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VillagerEmploymentData extends SavedData {

    private final Map<UUID, UUID> employers = new HashMap<>();

    private static final String DATA_NAME =
            "intelligent_villagers_employment";

    public static VillagerEmploymentData get(ServerLevel level) {

        return level.getServer()
                .overworld()
                .getDataStorage()
                .computeIfAbsent(
                        new SavedData.Factory<>(
                                VillagerEmploymentData::new,
                                VillagerEmploymentData::load,
                                null
                        ),
                        DATA_NAME
                );
    }

    public boolean hire(UUID villagerId, UUID playerId) {

        if (villagerId == null || playerId == null) {
            return false;
        }

        if (employers.containsKey(villagerId)) {
            return false;
        }

        employers.put(villagerId, playerId);
        setDirty();

        return true;
    }

    public boolean isHired(UUID villagerId) {
        return employers.containsKey(villagerId);
    }

    public UUID getEmployer(UUID villagerId) {
        return employers.get(villagerId);
    }

    public boolean isEmployer(UUID villagerId, UUID playerId) {

        if (villagerId == null || playerId == null) {
            return false;
        }

        return playerId.equals(employers.get(villagerId));
    }

    public boolean dismiss(UUID villagerId) {

        if (villagerId == null) {
            return false;
        }

        if (employers.remove(villagerId) == null) {
            return false;
        }

        setDirty();
        return true;
    }

    public static VillagerEmploymentData load(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {

        VillagerEmploymentData data =
                new VillagerEmploymentData();

        CompoundTag hiredVillagers =
                tag.getCompound("HiredVillagers");

        for (String villagerKey : hiredVillagers.getAllKeys()) {

            try {
                UUID villagerId = UUID.fromString(villagerKey);

                UUID playerId = UUID.fromString(
                        hiredVillagers.getString(villagerKey)
                );

                data.employers.put(villagerId, playerId);

            } catch (IllegalArgumentException ignored) {
                // Ignorar datos de contratación inválidos.
            }
        }

        return data;
    }

    @Override
    public CompoundTag save(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {

        CompoundTag hiredVillagers = new CompoundTag();

        for (Map.Entry<UUID, UUID> entry : employers.entrySet()) {

            hiredVillagers.putString(
                    entry.getKey().toString(),
                    entry.getValue().toString()
            );
        }

        tag.put("HiredVillagers", hiredVillagers);

        return tag;
    }
}

