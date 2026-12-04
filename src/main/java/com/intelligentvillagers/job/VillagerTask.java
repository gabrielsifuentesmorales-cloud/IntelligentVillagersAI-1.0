
package com.intelligentvillagers.job;

import net.minecraft.core.BlockPos;

public class VillagerTask {

    private VillagerTaskType taskType;
    private BlockPos targetPosition;
    private boolean completed;

    public VillagerTask(VillagerTaskType taskType) {
        this.taskType = taskType;
        this.targetPosition = null;
        this.completed = false;
    }

    // Obtener el tipo de tarea
    public VillagerTaskType getTaskType() {
        return taskType;
    }

    // Cambiar la etapa de la tarea
    public void setTaskType(VillagerTaskType taskType) {
        this.taskType = taskType;
    }

    // Obtener la posición objetivo
    public BlockPos getTargetPosition() {
        return targetPosition;
    }

    // Establecer la posición objetivo
    public void setTargetPosition(BlockPos targetPosition) {
        this.targetPosition = targetPosition;
    }

    // Comprobar si terminó la tarea
    public boolean isCompleted() {
        return completed;
    }

    // Marcar la tarea como completada
    public void complete() {
        this.completed = true;
    }
}

