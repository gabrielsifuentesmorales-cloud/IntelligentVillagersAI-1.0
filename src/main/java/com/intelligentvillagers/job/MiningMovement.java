
package com.intelligentvillagers.job;

import com.intelligentvillagers.IntelligentVillagers;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.pathfinder.Path;

import java.util.HashSet;
import java.util.Set;

public class MiningMovement {

    private static final double REACH_DISTANCE = 3.0;
    private static final double MOVEMENT_SPEED = 0.8;

    private BlockPos currentTarget = null;
    private BlockPos currentStandPosition = null;

    private final Set<BlockPos> attemptedPositions = new HashSet<>();

    public boolean moveToOre(Villager villager, BlockPos orePosition) {

        if (villager == null || orePosition == null) {
            return false;
        }

        PathNavigation navigation = villager.getNavigation();

        // Si ya existe una ruta activa hacia el mismo mineral, conservarla.
        if (currentTarget != null
                && currentTarget.equals(orePosition)
                && !navigation.isDone()) {
            return true;
        }

        // Si cambió el mineral, reiniciar los intentos.
        if (currentTarget == null || !currentTarget.equals(orePosition)) {
            currentTarget = orePosition.immutable();
            currentStandPosition = null;
            attemptedPositions.clear();
        } else if (currentStandPosition != null) {

            // La ruta terminó sin alcanzar el mineral.
            attemptedPositions.add(currentStandPosition);
            currentStandPosition = null;
        }

        BlockPos.MutableBlockPos candidate = new BlockPos.MutableBlockPos();

        // Buscar posiciones alternativas alrededor del mineral.
        for (int radius = 1; radius <= 3; radius++) {

            for (int dx = -radius; dx <= radius; dx++) {

                for (int dz = -radius; dz <= radius; dz++) {

                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }

                    for (int dy = -1; dy <= 1; dy++) {

                        candidate.set(
                                orePosition.getX() + dx,
                                orePosition.getY() + dy,
                                orePosition.getZ() + dz
                        );

                        BlockPos position = candidate.immutable();

                        if (attemptedPositions.contains(position)) {
                            continue;
                        }

                        Path path = navigation.createPath(position, 0);

                        if (path == null || !path.canReach()) {
                            attemptedPositions.add(position);
                            continue;
                        }

                        boolean started = navigation.moveTo(
                                path,
                                MOVEMENT_SPEED
                        );

                        if (started) {

                            currentStandPosition = position;

                            IntelligentVillagers.LOGGER.info(
                                    "MINERIA MOVIMIENTO: Nueva ruta hacia {} para alcanzar mineral {}",
                                    position,
                                    orePosition
                            );

                            return true;
                        }

                        attemptedPositions.add(position);
                    }
                }
            }
        }

        IntelligentVillagers.LOGGER.warn(
                "MINERIA MOVIMIENTO: Se agotaron las posiciones disponibles para llegar a {}",
                orePosition
        );

        currentStandPosition = null;
        return false;
    }

    public boolean hasReachedOre(Villager villager, BlockPos orePosition) {

        if (villager == null || orePosition == null) {
            return false;
        }

        return villager.distanceToSqr(orePosition.getCenter())
                <= REACH_DISTANCE * REACH_DISTANCE;
    }

    public void lookAtOre(Villager villager, BlockPos orePosition) {

        if (villager == null || orePosition == null) {
            return;
        }

        villager.getLookControl().setLookAt(
                orePosition.getX() + 0.5,
                orePosition.getY() + 0.5,
                orePosition.getZ() + 0.5
        );
    }

    public void stopMovement(Villager villager) {

        if (villager != null) {
            villager.getNavigation().stop();
        }

        currentTarget = null;
        currentStandPosition = null;
        attemptedPositions.clear();
    }
}
