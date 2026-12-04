
package com.intelligentvillagers.job;

import com.intelligentvillagers.profession.ProfessionType;

import java.util.UUID;

public class MiningTaskManager {

    private final VillagerJobManager jobManager;

    public MiningTaskManager(VillagerJobManager jobManager) {
        this.jobManager = jobManager;
    }

    // Comprobar si el aldeano puede realizar minería
    public boolean canMine(ProfessionType profession) {
        return profession == ProfessionType.MINER;
    }

    // Asignar una tarea minera
    public void startMining(UUID villagerId, ProfessionType profession) {

        if (villagerId == null || !canMine(profession)) {
            return;
        }

        if (jobManager.hasTask(villagerId)) {
            return;
        }

        VillagerTask task = new VillagerTask(
                VillagerTaskType.SEARCH_FOR_ORE
        );

        jobManager.assignTask(villagerId, task);
    }

    // Consultar si el minero tiene una tarea
    public boolean isMining(UUID villagerId) {

        VillagerTask task = jobManager.getTask(villagerId);

        return task != null
                && !task.isCompleted()
                && task.getTaskType() != VillagerTaskType.NONE;
    }
}

