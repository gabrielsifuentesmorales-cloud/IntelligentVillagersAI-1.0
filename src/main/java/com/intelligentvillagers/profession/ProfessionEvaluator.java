
package com.intelligentvillagers.profession;

import com.intelligentvillagers.memory.VillagerMemory;

public class ProfessionEvaluator {

    private static final int MINING_THRESHOLD = 5;
    private static final int STORAGE_THRESHOLD = 10;
    private static final int FARMING_THRESHOLD = 20;

    public ProfessionType evaluate(VillagerMemory memory) {

        if (memory == null) {
            return ProfessionType.NONE;
        }

        int farming = memory.remember("farming");
        int mining = memory.remember("mining");
        int storage = memory.remember("storage");

        // Comprobar si alcanza el conocimiento mínimo.
        boolean canMine = mining >= MINING_THRESHOLD;
        boolean canStore = storage >= STORAGE_THRESHOLD;
        boolean canFarm = farming >= FARMING_THRESHOLD;

        // Ninguna profesión cumple los requisitos.
        if (!canMine && !canStore && !canFarm) {
            return ProfessionType.NONE;
        }

        // Elegir la profesión con mayor conocimiento entre las que cumplen su requisito mínimo.
        int highestKnowledge = -1;
        ProfessionType selectedProfession = ProfessionType.NONE;

        if (canMine && mining > highestKnowledge) {
            highestKnowledge = mining;
            selectedProfession = ProfessionType.MINER;
        }

        if (canStore && storage > highestKnowledge) {
            highestKnowledge = storage;
            selectedProfession = ProfessionType.STORAGE_MANAGER;
        }

        if (canFarm && farming > highestKnowledge) {
            highestKnowledge = farming;
            selectedProfession = ProfessionType.FARMER;
        }

        return selectedProfession;
    }
}
