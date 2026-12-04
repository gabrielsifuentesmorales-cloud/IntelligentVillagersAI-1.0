
package com.intelligentvillagers.job;

import com.intelligentvillagers.ai.DecisionManager;
import com.intelligentvillagers.entity.VillagerData;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;

public class VillagerTaskController {

    private final MiningExtraction miningExtraction =
            new MiningExtraction();

    private final MiningExcavation miningExcavation =
            new MiningExcavation();

    private final ResourceCollection resourceCollection =
            new ResourceCollection();

    private final StorageTransfer storageTransfer =
            new StorageTransfer();

    public void tick(
            Villager villager,
            ServerLevel level,
            VillagerData data
    ) {

        if (villager == null || level == null || data == null) return;
        if (!villager.isAlive() || villager.isRemoved()) return;

        VillagerTask task = data.getCurrentTask();

        if (task == null || task.isCompleted()) return;

        // Comprobar si necesita almacenar recursos.
        if (data.shouldReturnToStorage()
                && task.getTaskType() != VillagerTaskType.COLLECT_RESOURCES
                && task.getTaskType() != VillagerTaskType.COLLECT_EXCAVATED_RESOURCES
                && task.getTaskType() != VillagerTaskType.FIND_STORAGE
                && task.getTaskType() != VillagerTaskType.MOVE_TO_STORAGE
                && task.getTaskType() != VillagerTaskType.DEPOSIT_RESOURCES) {

            data.stopMiningMovement(villager);
            data.updateTask(VillagerTaskType.FIND_STORAGE);
            return;
        }

        switch (task.getTaskType()) {

            // BUSCAR MINERALES

            case SEARCH_FOR_ORE:

                data.searchForOre(
                        level,
                        villager.blockPosition()
                );

                break;

            // DESPLAZARSE HACIA EL MINERAL

            case MOVE_TO_ORE:

                BlockPos movementTarget = task.getTargetPosition();

                if (movementTarget == null) {
                    data.stopMiningMovement(villager);
                    data.completeTask();
                    break;
                }

                boolean reached = data.hasReachedMiningTarget(villager);

                boolean visible = miningExtraction.hasLineOfSight(
                        level,
                        villager,
                        movementTarget
                );

                if (reached && visible) {

                    data.stopMiningMovement(villager);

                    data.lookAtMiningTarget(
                            villager,
                            movementTarget
                    );

                    data.updateTask(VillagerTaskType.EXTRACT_ORE);

                } else if (!visible || !reached) {

                    if (reached && !visible) {

                        data.stopMiningMovement(villager);

                        data.updateTask(
                                VillagerTaskType.EXCAVATE_BLOCK
                        );

                    } else {

                        boolean moving = data.moveToMiningTarget(villager);

                        if (!moving) {

                            data.stopMiningMovement(villager);

                            data.updateTask(
                                    VillagerTaskType.EXCAVATE_BLOCK
                            );
                        }
                    }
                }

                break;

            // EXCAVAR BLOQUES OBSTRUCTORES

            case EXCAVATE_BLOCK:

                BlockPos oreTarget = task.getTargetPosition();

                if (oreTarget == null) {
                    data.completeTask();
                    break;
                }

                // Comprobar si ya puede ver el mineral.
                if (miningExtraction.hasLineOfSight(
                        level,
                        villager,
                        oreTarget
                )) {

                    if (data.hasReachedMiningTarget(villager)) {

                        data.updateTask(
                                VillagerTaskType.EXTRACT_ORE
                        );

                    } else {

                        data.updateTask(
                                VillagerTaskType.MOVE_TO_ORE
                        );
                    }

                    break;
                }

                BlockPos obstruction = miningExcavation.findObstruction(
                        level,
                        villager,
                        oreTarget
                );

                if (obstruction == null) {

                    data.completeTask();
                    break;
                }

                villager.getLookControl().setLookAt(
                        obstruction.getX() + 0.5,
                        obstruction.getY() + 0.5,
                        obstruction.getZ() + 0.5
                );

                boolean excavated = miningExcavation.excavateBlock(
                        level,
                        villager,
                        obstruction
                );

                if (excavated) {

                    data.updateTask(
                            VillagerTaskType.COLLECT_EXCAVATED_RESOURCES
                    );

                } else {

                    data.completeTask();
                }

                break;

            // RECOGER RECURSOS DE LA EXCAVACIÓN

            case COLLECT_EXCAVATED_RESOURCES:

                resourceCollection.collectNearbyResources(
                        level,
                        villager,
                        data
                );

                if (data.shouldReturnToStorage()) {

                    data.updateTask(
                            VillagerTaskType.FIND_STORAGE
                    );

                } else {

                    data.updateTask(
                            VillagerTaskType.MOVE_TO_ORE
                    );
                }

                break;

            // EXTRAER MINERAL

            case EXTRACT_ORE:

                BlockPos extractionTarget = task.getTargetPosition();

                if (extractionTarget == null) {
                    data.completeTask();
                    break;
                }

                data.lookAtMiningTarget(
                        villager,
                        extractionTarget
                );

                boolean extracted = miningExtraction.extractOre(
                        level,
                        villager,
                        extractionTarget
                );

                if (extracted) {

                    data.registerZoneResult(extractionTarget, true);

                    data.markOreDepleted(extractionTarget);

                    data.learnFromJob(
                            DecisionManager.Action.MINING,
                            true
                    );

                    data.updateTask(
                            VillagerTaskType.COLLECT_RESOURCES
                    );

                } else {

                    data.registerZoneResult(extractionTarget, false);

                    data.learnFromJob(
                            DecisionManager.Action.MINING,
                            false
                    );

                    data.completeTask();
                }

                break;

            // RECOGER RECURSOS

            case COLLECT_RESOURCES:

                resourceCollection.collectNearbyResources(
                        level,
                        villager,
                        data
                );

                if (data.shouldReturnToStorage()) {

                    data.updateTask(
                            VillagerTaskType.FIND_STORAGE
                    );

                } else {

                    data.updateTask(
                            VillagerTaskType.SEARCH_FOR_ORE
                    );
                }

                break;

            // EXPLORACIÓN

            case EXPLORE_AREA:

                BlockPos explorationTarget =
                        data.findExplorationTarget(level, villager);

                if (explorationTarget != null) {

                    task.setTargetPosition(explorationTarget);

                    data.updateTask(
                            VillagerTaskType.MOVE_TO_EXPLORATION_TARGET
                    );

                } else {

                    data.completeTask();
                }

                break;

            case MOVE_TO_EXPLORATION_TARGET:

                BlockPos explorationPosition = task.getTargetPosition();

                if (explorationPosition == null) {
                    data.completeTask();
                    break;
                }

                if (villager.blockPosition().distSqr(explorationPosition) < 4) {

                    villager.getNavigation().stop();

                    data.rememberExploredArea(explorationPosition);

                    data.updateTask(
                            VillagerTaskType.SEARCH_FOR_ORE
                    );

                } else {

                    data.moveToExplorationTarget(
                            villager,
                            explorationPosition
                    );
                }

                break;

            // ALMACENAMIENTO

            case FIND_STORAGE:

                BlockPos storagePosition =
                        data.findStorage(level, villager.blockPosition());

                if (storagePosition != null) {

                    task.setTargetPosition(storagePosition);

                    data.updateTask(
                            VillagerTaskType.MOVE_TO_STORAGE
                    );

                } else {

                    data.completeTask();
                }

                break;

            case MOVE_TO_STORAGE:

                BlockPos chestPosition = task.getTargetPosition();

                if (chestPosition == null) {
                    data.completeTask();
                    break;
                }

                if (villager.blockPosition().distSqr(chestPosition) < 4) {

                    villager.getNavigation().stop();

                    data.updateTask(
                            VillagerTaskType.DEPOSIT_RESOURCES
                    );

                } else {

                    data.moveToStorage(
                            villager,
                            chestPosition
                    );
                }

                break;

            case DEPOSIT_RESOURCES:

                BlockPos depositPosition = task.getTargetPosition();

                boolean deposited = storageTransfer.depositResources(
                        level,
                        data,
                        depositPosition,
                        villager.getX(),
                        villager.getY(),
                        villager.getZ()
                );

                if (deposited) {

                    data.updateTask(
                            VillagerTaskType.SEARCH_FOR_ORE
                    );

                } else {

                    data.completeTask();
                }

                break;

            case RETURN_TO_STORAGE:

                data.updateTask(
                        VillagerTaskType.FIND_STORAGE
                );

                break;

            case NONE:

                data.completeTask();

                break;
        }
    }
}