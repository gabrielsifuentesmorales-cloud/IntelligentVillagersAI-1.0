
package com.intelligentvillagers.job;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VillagerJobManager {

    private final Map<UUID, VillagerTask> activeTasks =
            new HashMap<>();

    // Asignar una tarea a un aldeano
    public void assignTask(
            UUID villagerId,
            VillagerTask task
    ) {
        if (villagerId == null || task == null) {
            return;
        }

        activeTasks.put(villagerId, task);
    }

    // Consultar la tarea de un aldeano
    public VillagerTask getTask(UUID villagerId) {
        return activeTasks.get(villagerId);
    }

    // Comprobar si tiene una tarea activa
    public boolean hasTask(UUID villagerId) {
        VillagerTask task = activeTasks.get(villagerId);

        return task != null && !task.isCompleted();
    }

    // Cambiar la etapa de su tarea
    public void updateTask(
            UUID villagerId,
            VillagerTaskType newType
    ) {
        VillagerTask task = activeTasks.get(villagerId);

        if (task != null && !task.isCompleted()) {
            task.setTaskType(newType);
        }
    }

    // Finalizar y retirar una tarea
    public void completeTask(UUID villagerId) {
        VillagerTask task = activeTasks.remove(villagerId);

        if (task != null) {
            task.complete();
        }
    }

    // Eliminar una tarea sin marcarla como completada
    public void removeTask(UUID villagerId) {
        activeTasks.remove(villagerId);
    }

    // Obtener la cantidad de tareas activas
    public int getActiveTaskCount() {
        return activeTasks.size();
    }
}

