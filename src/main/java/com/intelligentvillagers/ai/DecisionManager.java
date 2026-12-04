
package com.intelligentvillagers.ai;

import com.intelligentvillagers.memory.VillagerMemory;

import java.util.Map;

public class DecisionManager {

    public enum Action {
        EXPLORE,
        MINING,
        FARMING,
        STORAGE
    }

    // Seleccionar una acción según los conocimientos del aldeano
    public Action chooseAction(VillagerMemory memory) {

        if (memory == null) {
            return Action.EXPLORE;
        }

        Map<String, Integer> knowledge = memory.getKnowledge();

        int miningScore = knowledge.getOrDefault("mining", 0);
        int farmingScore = knowledge.getOrDefault("farming", 0);
        int storageScore = knowledge.getOrDefault("storage", 0);

        int highestScore = Math.max(
                miningScore,
                Math.max(farmingScore, storageScore)
        );

        if (highestScore <= 0) {
            return Action.EXPLORE;
        }

        if (miningScore == highestScore) {
            return Action.MINING;
        }

        if (farmingScore == highestScore) {
            return Action.FARMING;
        }

        return Action.STORAGE;
    }

    // Explicar por qué se seleccionó una acción
    public String getDecisionReason(VillagerMemory memory) {

        Action action = chooseAction(memory);

        return switch (action) {
            case EXPLORE ->
                    "El aldeano no tiene conocimientos suficientes. Explorará.";

            case MINING ->
                    "El aldeano conoce actividades mineras y las priorizará.";

            case FARMING ->
                    "El aldeano conoce actividades agrícolas y las priorizará.";

            case STORAGE ->
                    "El aldeano conoce actividades de almacenamiento y las priorizará.";
        };
    }
}
