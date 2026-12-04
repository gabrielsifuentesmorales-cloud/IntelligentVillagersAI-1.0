
package com.intelligentvillagers.memory;

import com.intelligentvillagers.profession.ProfessionMode;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class VillagerMemoryData extends SavedData {

    private final Map<String, VillagerMemory> memories = new HashMap<>();

    public VillagerMemory getMemory(String villagerId) {
        return memories.computeIfAbsent(
                villagerId,
                id -> new VillagerMemory()
        );
    }

    public VillagerMemory getMemory(UUID villagerId) {
        return getMemory(villagerId.toString());
    }

    public void saveMemory(String villagerId, VillagerMemory memory) {
        memories.put(villagerId, memory);
        setDirty();
    }

    public void markDirty() {
        setDirty();
    }

    public static VillagerMemoryData get(ServerLevel level) {
        return level.getServer()
                .overworld()
                .getDataStorage()
                .computeIfAbsent(
                        new SavedData.Factory<>(
                                VillagerMemoryData::new,
                                VillagerMemoryData::load,
                                null
                        ),
                        "intelligent_villagers_memory"
                );
    }

    public static VillagerMemoryData load(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        VillagerMemoryData data = new VillagerMemoryData();

        CompoundTag villagersTag = tag.getCompound("Villagers");

        for (String villagerId : villagersTag.getAllKeys()) {
            CompoundTag memoryTag = villagersTag.getCompound(villagerId);

            VillagerMemory memory = new VillagerMemory();

            int experience = memoryTag.getInt("Experience");
            int successfulJobs = memoryTag.getInt("SuccessfulJobs");
            int failedJobs = memoryTag.getInt("FailedJobs");

            Map<String, Integer> knowledge = new HashMap<>();
            CompoundTag knowledgeTag = memoryTag.getCompound("Knowledge");

            for (String key : knowledgeTag.getAllKeys()) {
                knowledge.put(key, knowledgeTag.getInt(key));
            }

            memory.restore(
                    experience,
                    successfulJobs,
                    failedJobs,
                    knowledge
            );

            // Restaurar profesión.
            if (memoryTag.contains("Profession", Tag.TAG_STRING)) {
                try {
                    memory.setProfession(
                            com.intelligentvillagers.profession.ProfessionType.valueOf(
                                    memoryTag.getString("Profession")
                            )
                    );
                } catch (IllegalArgumentException ignored) {
                    memory.setProfession(
                            com.intelligentvillagers.profession.ProfessionType.NONE
                    );
                }
            }

            // Restaurar modalidad de profesión.
            if (memoryTag.contains("ProfessionMode", Tag.TAG_STRING)) {
                try {
                    memory.setProfessionMode(
                            ProfessionMode.valueOf(
                                    memoryTag.getString("ProfessionMode")
                            )
                    );
                } catch (IllegalArgumentException ignored) {
                    memory.setProfessionMode(ProfessionMode.AUTONOMOUS);
                }
            }

            memory.restoreSpatialMemory(
                    readLongSet(memoryTag, "ExploredAreas"),
                    readLongSet(memoryTag, "KnownOrePositions"),
                    readLongSet(memoryTag, "DepletedOrePositions")
            );

            memory.restoreZoneOrePotential(
                    readIntegerMap(memoryTag, "ZoneOrePotential")
            );

            memory.restoreZoneProductivity(
                    readIntegerMap(memoryTag, "ZoneProductivity")
            );

            data.memories.put(villagerId, memory);
        }

        return data;
    }

    @Override
    public CompoundTag save(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        CompoundTag villagersTag = new CompoundTag();

        for (Map.Entry<String, VillagerMemory> entry : memories.entrySet()) {
            CompoundTag memoryTag = new CompoundTag();
            VillagerMemory memory = entry.getValue();

            memoryTag.putInt("Experience", memory.getExperience());
            memoryTag.putInt("SuccessfulJobs", memory.getSuccessfulJobs());
            memoryTag.putInt("FailedJobs", memory.getFailedJobs());

            memoryTag.putString(
                    "Profession",
                    memory.getProfession().name()
            );

            memoryTag.putString(
                    "ProfessionMode",
                    memory.getProfessionMode().name()
            );

            CompoundTag knowledgeTag = new CompoundTag();

            for (Map.Entry<String, Integer> knowledgeEntry
                    : memory.getKnowledge().entrySet()) {
                knowledgeTag.putInt(
                        knowledgeEntry.getKey(),
                        knowledgeEntry.getValue()
                );
            }

            memoryTag.put("Knowledge", knowledgeTag);

            memoryTag.put(
                    "ExploredAreas",
                    new LongArrayTag(toArray(memory.getExploredAreas()))
            );

            memoryTag.put(
                    "KnownOrePositions",
                    new LongArrayTag(toArray(memory.getKnownOrePositions()))
            );

            memoryTag.put(
                    "DepletedOrePositions",
                    new LongArrayTag(toArray(memory.getDepletedOrePositions()))
            );

            memoryTag.put(
                    "ZoneOrePotential",
                    writeIntegerMap(memory.getZoneOrePotential())
            );

            memoryTag.put(
                    "ZoneProductivity",
                    writeIntegerMap(memory.getZoneProductivity())
            );

            villagersTag.put(entry.getKey(), memoryTag);
        }

        tag.put("Villagers", villagersTag);

        return tag;
    }

    private static Set<Long> readLongSet(CompoundTag tag, String key) {
        Set<Long> result = new HashSet<>();

        if (!tag.contains(key, Tag.TAG_LONG_ARRAY)) {
            return result;
        }

        for (long value : tag.getLongArray(key)) {
            result.add(value);
        }

        return result;
    }

    private static long[] toArray(Set<Long> values) {
        long[] result = new long[values.size()];
        int index = 0;

        for (long value : values) {
            result[index++] = value;
        }

        return result;
    }

    private static CompoundTag writeIntegerMap(Map<Long, Integer> values) {
        CompoundTag tag = new CompoundTag();

        for (Map.Entry<Long, Integer> entry : values.entrySet()) {
            tag.putInt(
                    Long.toString(entry.getKey()),
                    entry.getValue()
            );
        }

        return tag;
    }

    private static Map<Long, Integer> readIntegerMap(
            CompoundTag parent,
            String key
    ) {
        Map<Long, Integer> result = new HashMap<>();

        CompoundTag savedTag = parent.getCompound(key);

        for (String savedKey : savedTag.getAllKeys()) {
            try {
                long zoneKey = Long.parseLong(savedKey);
                int value = savedTag.getInt(savedKey);

                result.put(zoneKey, Math.max(0, value));
            } catch (NumberFormatException ignored) {
                // Ignorar claves inválidas.
            }
        }

        return result;
    }
}
