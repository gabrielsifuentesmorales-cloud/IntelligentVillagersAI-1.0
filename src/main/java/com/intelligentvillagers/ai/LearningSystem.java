
package com.intelligentvillagers.ai;

import com.intelligentvillagers.memory.VillagerMemory;

public class LearningSystem {

    private static final int SUCCESS_REWARD = 2;
    private static final int FAILURE_PENALTY = 1;

    // Aprender a partir del resultado de un trabajo
    public void learnFromResult(
            VillagerMemory memory,
            DecisionManager.Action action,
            boolean successful
    ) {

        if (memory == null || action == null) {
            return;
        }

        String knowledgeKey = getKnowledgeKey(action);

        if (successful) {

            int currentKnowledge = memory.remember(knowledgeKey);

            memory.learn(
                    knowledgeKey,
                    currentKnowledge + SUCCESS_REWARD
            );

            memory.registerSuccessfulJob();

        } else {

            int currentKnowledge = memory.remember(knowledgeKey);

            memory.learn(
                    knowledgeKey,
                    Math.max(0, currentKnowledge - FAILURE_PENALTY)
            );

            memory.registerFailedJob();
        }
    }

    // Relacionar cada acción con su conocimiento
    private String getKnowledgeKey(DecisionManager.Action action) {

        return switch (action) {
            case MINING -> "mining";
            case FARMING -> "farming";
            case STORAGE -> "storage";
            case EXPLORE -> "exploration";
        };
    }
}

