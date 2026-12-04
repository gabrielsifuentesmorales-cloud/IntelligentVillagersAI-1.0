
package com.intelligentvillagers.entity;

import com.intelligentvillagers.ai.DecisionManager;
import com.intelligentvillagers.ai.LearningSystem;
import com.intelligentvillagers.memory.VillagerMemory;
import com.intelligentvillagers.memory.VillagerMemoryData;
import com.intelligentvillagers.profession.ProfessionManager;
import com.intelligentvillagers.profession.ProfessionMode;
import com.intelligentvillagers.profession.ProfessionType;
import com.intelligentvillagers.job.VillagerJobManager;
import com.intelligentvillagers.job.VillagerTask;
import com.intelligentvillagers.job.VillagerTaskType;
import com.intelligentvillagers.job.MiningTaskManager;
import com.intelligentvillagers.job.MiningBehavior;
import com.intelligentvillagers.job.MiningMovement;
import com.intelligentvillagers.job.ExplorationBehavior;
import com.intelligentvillagers.job.StorageBehavior;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.npc.Villager;

import java.util.UUID;

public class VillagerData {

    private final UUID villagerId;

    private final VillagerMemory memory;
    private final VillagerMemoryData memoryData;

    // Persistencia del inventario.
    private final VillagerInventoryData inventoryData;
    private final HolderLookup.Provider registries;

    private final DecisionManager decisionManager;
    private final LearningSystem learningSystem;
    private final ProfessionManager professionManager;
    private final MiningTaskManager miningTaskManager;
    private final VillagerJobManager jobManager;
    private final MiningBehavior miningBehavior;
    private final MiningMovement miningMovement;
    private final VillagerInventory villagerInventory;
    private final ExplorationBehavior explorationBehavior;
    private final StorageBehavior storageBehavior;
    private final VillagerEmploymentData employmentData;

    public VillagerData(ServerLevel level, UUID villagerId) {

        this.villagerId = villagerId;

        this.registries = level.registryAccess();

        this.memoryData = VillagerMemoryData.get(level);
        this.memory = memoryData.getMemory(villagerId);

        this.inventoryData = VillagerInventoryData.get(level);

        this.decisionManager = new DecisionManager();
        this.learningSystem = new LearningSystem();
        this.professionManager = new ProfessionManager();
        this.jobManager = new VillagerJobManager();
        this.miningTaskManager = new MiningTaskManager(jobManager);
        this.miningBehavior = new MiningBehavior();
        this.miningMovement = new MiningMovement();
        this.villagerInventory = new VillagerInventory();
        this.explorationBehavior = new ExplorationBehavior();
        this.storageBehavior = new StorageBehavior();
        this.employmentData = VillagerEmploymentData.get(level);

        // Recuperar el inventario guardado del aldeano.
        inventoryData.loadInventory(
                villagerId,
                villagerInventory.getInventory(),
                registries
        );
    }

    public UUID getVillagerId() {
        return villagerId;
    }

    public VillagerMemory getMemory() {
        return memory;
    }

    public DecisionManager.Action makeDecision() {
        return decisionManager.chooseAction(memory);
    }

    public String getDecisionReason() {
        return decisionManager.getDecisionReason(memory);
    }

    // APRENDIZAJE Y PROFESIONES

    public void learnFromJob(
            DecisionManager.Action action,
            boolean successful
    ) {

        learningSystem.learnFromResult(memory, action, successful);

        updateProfession();

        memoryData.markDirty();
    }

    public ProfessionType evaluateProfession() {
        return professionManager.evaluateProfession(memory);
    }

    public ProfessionType getProfession() {
        return memory.getProfession();
    }

    public ProfessionMode getProfessionMode() {
        return memory.getProfessionMode();
    }

    public void updateProfession() {

        if (memory.getProfessionMode() == ProfessionMode.MANUAL) {
            return;
        }

        ProfessionType newProfession =
                professionManager.evaluateProfession(memory);

        if (newProfession != memory.getProfession()) {
            memory.setProfession(newProfession);
            memoryData.markDirty();
        }
    }

    public boolean assignProfession(ProfessionType profession) {

        if (profession == null || profession == ProfessionType.NONE) {
            return false;
        }

        memory.setProfession(profession);
        memory.setProfessionMode(ProfessionMode.MANUAL);

        memoryData.markDirty();

        return true;
    }

    public void enableAutonomousProfession() {

        memory.setProfessionMode(ProfessionMode.AUTONOMOUS);

        updateProfession();

        memoryData.markDirty();
    }

    // SISTEMA DE TAREAS

    public void assignTask(VillagerTaskType taskType) {
        VillagerTask task = new VillagerTask(taskType);
        jobManager.assignTask(villagerId, task);
    }

    public VillagerTask getCurrentTask() {
        return jobManager.getTask(villagerId);
    }

    public boolean hasActiveTask() {
        return jobManager.hasTask(villagerId);
    }

    public void updateTask(VillagerTaskType taskType) {
        jobManager.updateTask(villagerId, taskType);
    }

    public void completeTask() {
        jobManager.completeTask(villagerId);
    }

    // SISTEMA DE MINERÍA

    public void startMiningTask() {
        miningTaskManager.startMining(villagerId, getProfession());
    }

    public boolean isMining() {
        return miningTaskManager.isMining(villagerId);
    }

    public BlockPos searchForOre(
            ServerLevel level,
            BlockPos villagerPosition
    ) {

        VillagerTask task = getCurrentTask();

        if (task == null
                || task.isCompleted()
                || task.getTaskType() != VillagerTaskType.SEARCH_FOR_ORE) {
            return null;
        }

        BlockPos orePosition = miningBehavior.findNearbyOre(
                level,
                villagerPosition,
                this
        );

        if (orePosition != null) {
            task.setTargetPosition(orePosition);
            task.setTaskType(VillagerTaskType.MOVE_TO_ORE);
        } else {
            updateTask(VillagerTaskType.EXPLORE_AREA);
        }

        return orePosition;
    }

    public boolean moveToMiningTarget(Villager villager) {

        VillagerTask task = getCurrentTask();

        if (task == null
                || task.isCompleted()
                || task.getTaskType() != VillagerTaskType.MOVE_TO_ORE) {
            return false;
        }

        return miningMovement.moveToOre(
                villager,
                task.getTargetPosition()
        );
    }

    public boolean hasReachedMiningTarget(Villager villager) {

        VillagerTask task = getCurrentTask();

        if (task == null
                || task.isCompleted()
                || task.getTaskType() != VillagerTaskType.MOVE_TO_ORE) {
            return false;
        }

        return miningMovement.hasReachedOre(
                villager,
                task.getTargetPosition()
        );
    }

    public void lookAtMiningTarget(
            Villager villager,
            BlockPos orePosition
    ) {
        miningMovement.lookAtOre(villager, orePosition);
    }

    public void stopMiningMovement(Villager villager) {
        miningMovement.stopMovement(villager);
    }

    // INVENTARIO Y PERSISTENCIA

    public VillagerInventory getVillagerInventory() {
        return villagerInventory;
    }

    public boolean hasInventorySpace() {
        return !villagerInventory.isFull();
    }

    public boolean shouldReturnToStorage() {
        return villagerInventory.shouldDepositResources();
    }

    // Guardar el inventario del aldeano.
    public void saveInventory() {

        inventoryData.saveInventory(
                villagerId,
                villagerInventory.getInventory(),
                registries
        );
    }

    // EXPLORACIÓN

    public BlockPos findExplorationTarget(
            ServerLevel level,
            Villager villager
    ) {

        return explorationBehavior.findExplorationTarget(
                level,
                villager,
                this
        );
    }

    public boolean moveToExplorationTarget(
            Villager villager,
            BlockPos target
    ) {

        if (villager == null || target == null) {
            return false;
        }

        return villager.getNavigation().moveTo(
                target.getX() + 0.5,
                target.getY(),
                target.getZ() + 0.5,
                0.8
        );
    }

    // ALMACENAMIENTO

    public BlockPos findStorage(
            ServerLevel level,
            BlockPos villagerPosition
    ) {

        return storageBehavior.findNearbyStorage(
                level,
                villagerPosition
        );
    }

    public boolean moveToStorage(
            Villager villager,
            BlockPos target
    ) {

        if (villager == null || target == null) {
            return false;
        }

        return villager.getNavigation().moveTo(
                target.getX() + 0.5,
                target.getY(),
                target.getZ() + 0.5,
                0.8
        );
    }

    // MEMORIA ESPACIAL

    public void rememberExploredArea(BlockPos position) {

        if (position == null) {
            return;
        }

        boolean added = memory.markAreaExplored(
                position.getX(),
                position.getZ()
        );

        if (added) {
            memoryData.markDirty();
        }
    }

    public boolean hasExploredArea(BlockPos position) {

        if (position == null) {
            return false;
        }

        return memory.isAreaExplored(
                position.getX(),
                position.getZ()
        );
    }

    public void rememberOrePosition(BlockPos position) {

        if (position == null) {
            return;
        }

        boolean added = memory.rememberOre(
                position.asLong(),
                position.getX(),
                position.getZ()
        );

        if (added) {
            memoryData.markDirty();
        }
    }

    public boolean rememberOre(BlockPos position) {

        if (position == null) {
            return false;
        }

        boolean added = memory.rememberOre(
                position.asLong(),
                position.getX(),
                position.getZ()
        );

        if (added) {
            memoryData.markDirty();
        }

        return added;
    }

    public boolean knowsOrePosition(BlockPos position) {

        if (position == null) {
            return false;
        }

        return memory.getKnownOrePositions()
                .contains(position.asLong());
    }

    public void markOreDepleted(BlockPos position) {

        if (position == null) {
            return;
        }

        boolean added = memory.markOreDepleted(
                position.asLong(),
                position.getX(),
                position.getZ()
        );

        if (added) {
            memoryData.markDirty();
        }
    }

    public boolean isOreDepleted(BlockPos position) {

        if (position == null) {
            return false;
        }

        return memory.isOreDepleted(position.asLong());
    }

    // POTENCIAL DE MINERÍA POR ZONAS

    public int getAreaOrePotential(BlockPos position) {

        if (position == null) {
            return 0;
        }

        return memory.getAreaOrePotential(
                position.getX(),
                position.getZ()
        );
    }

    // PRODUCTIVIDAD POR ZONAS

    public void registerZoneResult(
            BlockPos position,
            boolean successful
    ) {

        if (position == null) {
            return;
        }

        memory.registerZoneResult(
                position.getX(),
                position.getZ(),
                successful
        );

        memoryData.markDirty();
    }

    public int getAreaProductivity(BlockPos position) {

        if (position == null) {
            return 0;
        }

        return memory.getAreaProductivity(
                position.getX(),
                position.getZ()
        );
    }

    // SISTEMA DE CONTRATACIÓN

    public boolean hire(Player player) {

        if (player == null) {
            return false;
        }

        return employmentData.hire(
                villagerId,
                player.getUUID()
        );
    }

    public boolean isHired() {
        return employmentData.isHired(villagerId);
    }

    public boolean isEmployer(Player player) {

        if (player == null) {
            return false;
        }

        return employmentData.isEmployer(
                villagerId,
                player.getUUID()
        );
    }

    public UUID getEmployer() {
        return employmentData.getEmployer(villagerId);
    }

    public boolean dismiss() {
        return employmentData.dismiss(villagerId);
    }
}
