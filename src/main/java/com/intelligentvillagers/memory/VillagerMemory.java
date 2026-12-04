
package com.intelligentvillagers.memory;

import com.intelligentvillagers.profession.ProfessionType;
import com.intelligentvillagers.profession.ProfessionMode;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class VillagerMemory {

    private int experience;
    private int successfulJobs;
    private int failedJobs;

    private final Map<String, Integer> knowledge = new HashMap<>();

    private ProfessionType profession = ProfessionType.NONE;

    // Modalidad de la profesion
    private ProfessionMode professionMode = ProfessionMode.AUTONOMOUS;

    // Memoria espacial
    private final Set<Long> exploredAreas = new HashSet<>();
    private final Set<Long> knownOrePositions = new HashSet<>();
    private final Set<Long> depletedOrePositions = new HashSet<>();

    // Informacion de las zonas
    private final Map<Long, Integer> zoneOrePotential = new HashMap<>();
    private final Map<Long, Integer> zoneProductivity = new HashMap<>();

    // EXPERIENCIA Y CONOCIMIENTO

    public int getExperience() {
        return experience;
    }

    public int getSuccessfulJobs() {
        return successfulJobs;
    }

    public int getFailedJobs() {
        return failedJobs;
    }

    public int remember(String key) {
        return knowledge.getOrDefault(key, 0);
    }

    public void learn(String key, int amount) {
        if (key == null) return;

        knowledge.put(key, Math.max(0, amount));
    }

    public Map<String, Integer> getKnowledge() {
        return knowledge;
    }

    public void registerSuccessfulJob() {
        successfulJobs++;
        experience++;
    }

    public void registerFailedJob() {
        failedJobs++;
    }

    // PROFESION Y MODALIDAD

    public ProfessionType getProfession() {
        return profession;
    }

    public void setProfession(ProfessionType profession) {
        this.profession = profession != null
                ? profession
                : ProfessionType.NONE;
    }

    public ProfessionMode getProfessionMode() {
        return professionMode;
    }

    public void setProfessionMode(ProfessionMode professionMode) {
        this.professionMode = professionMode != null
                ? professionMode
                : ProfessionMode.AUTONOMOUS;
    }

    // EXPLORACION

    public boolean markAreaExplored(int blockX, int blockZ) {
        return exploredAreas.add(getAreaKey(blockX, blockZ));
    }

    public boolean isAreaExplored(int blockX, int blockZ) {
        return exploredAreas.contains(getAreaKey(blockX, blockZ));
    }

    public Set<Long> getExploredAreas() {
        return exploredAreas;
    }

    // MEMORIA DE MINERALES

    public boolean rememberOre(long orePosition, int blockX, int blockZ) {

        boolean added = knownOrePositions.add(orePosition);

        if (added) {
            long areaKey = getAreaKey(blockX, blockZ);
            zoneOrePotential.merge(areaKey, 1, Integer::sum);
        }

        return added;
    }

    public boolean markOreDepleted(
            long orePosition,
            int blockX,
            int blockZ
    ) {

        boolean added = depletedOrePositions.add(orePosition);

        if (added) {
            long areaKey = getAreaKey(blockX, blockZ);

            zoneOrePotential.compute(areaKey, (key, value) -> {
                if (value == null || value <= 1) {
                    return 0;
                }

                return value - 1;
            });
        }

        return added;
    }

    public boolean isOreDepleted(long orePosition) {
        return depletedOrePositions.contains(orePosition);
    }

    public Set<Long> getKnownOrePositions() {
        return knownOrePositions;
    }

    public Set<Long> getDepletedOrePositions() {
        return depletedOrePositions;
    }

    // POTENCIAL MINERO POR ZONAS

    public int getAreaOrePotential(int blockX, int blockZ) {
        return zoneOrePotential.getOrDefault(
                getAreaKey(blockX, blockZ),
                0
        );
    }

    public Map<Long, Integer> getZoneOrePotential() {
        return zoneOrePotential;
    }

    public void restoreZoneOrePotential(
            Map<Long, Integer> savedPotential
    ) {
        zoneOrePotential.clear();

        if (savedPotential != null) {
            zoneOrePotential.putAll(savedPotential);
        }
    }

    // PRODUCTIVIDAD POR ZONAS

    public void registerZoneResult(
            int blockX,
            int blockZ,
            boolean successful
    ) {

        long areaKey = getAreaKey(blockX, blockZ);

        zoneProductivity.compute(areaKey, (key, value) -> {
            int current = value == null ? 0 : value;

            if (successful) {
                return current + 2;
            }

            return Math.max(0, current - 1);
        });
    }

    public int getAreaProductivity(int blockX, int blockZ) {
        return zoneProductivity.getOrDefault(
                getAreaKey(blockX, blockZ),
                0
        );
    }

    public Map<Long, Integer> getZoneProductivity() {
        return zoneProductivity;
    }

    public void restoreZoneProductivity(
            Map<Long, Integer> savedProductivity
    ) {
        zoneProductivity.clear();

        if (savedProductivity != null) {
            zoneProductivity.putAll(savedProductivity);
        }
    }

    // RESTAURAR MEMORIA

    public void restore(
            int experience,
            int successfulJobs,
            int failedJobs,
            Map<String, Integer> savedKnowledge
    ) {

        this.experience = experience;
        this.successfulJobs = successfulJobs;
        this.failedJobs = failedJobs;

        knowledge.clear();

        if (savedKnowledge != null) {
            knowledge.putAll(savedKnowledge);
        }
    }

    public void restoreSpatialMemory(
            Set<Long> savedExploredAreas,
            Set<Long> savedKnownOrePositions,
            Set<Long> savedDepletedOrePositions
    ) {

        exploredAreas.clear();
        knownOrePositions.clear();
        depletedOrePositions.clear();

        if (savedExploredAreas != null) {
            exploredAreas.addAll(savedExploredAreas);
        }

        if (savedKnownOrePositions != null) {
            knownOrePositions.addAll(savedKnownOrePositions);
        }

        if (savedDepletedOrePositions != null) {
            depletedOrePositions.addAll(savedDepletedOrePositions);
        }
    }

    // IDENTIFICAR ZONAS DE 8 x 8 BLOQUES

    private long getAreaKey(int blockX, int blockZ) {

        int areaX = Math.floorDiv(blockX, 8);
        int areaZ = Math.floorDiv(blockZ, 8);

        return ((long) areaX << 32)
                | (areaZ & 0xFFFFFFFFL);
    }
}
