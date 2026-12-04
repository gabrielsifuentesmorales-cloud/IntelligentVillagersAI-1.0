
package com.intelligentvillagers.profession;

import com.intelligentvillagers.memory.VillagerMemory;

public class ProfessionManager {

    private final ProfessionEvaluator evaluator;

    public ProfessionManager() {
        this.evaluator = new ProfessionEvaluator();
    }

    // Determinar qué profesión puede desarrollar el aldeano
    public ProfessionType evaluateProfession(VillagerMemory memory) {
        return evaluator.evaluate(memory);
    }

    // Obtener el nombre de la profesión
    public String getProfessionName(VillagerMemory memory) {
        ProfessionType profession = evaluateProfession(memory);
        return profession.getDisplayName();
    }

}