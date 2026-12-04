
package com.intelligentvillagers.job;

import com.intelligentvillagers.IntelligentVillagers;
import com.intelligentvillagers.entity.VillagerData;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public class MiningBehavior {

    private static final int SEARCH_RADIUS = 16;

    // Búsqueda utilizada por los mineros contratados.
    public BlockPos findNearbyOre(
            ServerLevel level,
            BlockPos villagerPosition,
            VillagerData data
    ) {

        if (level == null || villagerPosition == null || data == null) {
            return null;
        }

        BlockPos bestOre = null;
        double nearestDistance = Double.MAX_VALUE;

        int checkedBlocks = 0;
        int foundOres = 0;

        for (BlockPos position : BlockPos.betweenClosed(
                villagerPosition.offset(
                        -SEARCH_RADIUS,
                        -SEARCH_RADIUS,
                        -SEARCH_RADIUS
                ),
                villagerPosition.offset(
                        SEARCH_RADIUS,
                        SEARCH_RADIUS,
                        SEARCH_RADIUS
                )
        )) {

            checkedBlocks++;

            if (!isOre(level, position)) {
                continue;
            }

            if (data.isOreDepleted(position)) {
                continue;
            }

            foundOres++;

            double distance = position.distToCenterSqr(
                    villagerPosition.getX(),
                    villagerPosition.getY(),
                    villagerPosition.getZ()
            );

            if (distance < nearestDistance) {
                nearestDistance = distance;
                bestOre = position.immutable();
            }
        }

        if (bestOre == null) {

            IntelligentVillagers.LOGGER.info(
                    "BUSQUEDA MINERA: Aldeano {} | Bloques revisados: {} | Menas encontradas: {} | Sin objetivo",
                    data.getVillagerId(),
                    checkedBlocks,
                    foundOres
            );

        } else {

            data.rememberOrePosition(bestOre);

            IntelligentVillagers.LOGGER.info(
                    "BUSQUEDA MINERA: Aldeano {} | Menas encontradas: {} | Objetivo más cercano: {} | Distancia: {}",
                    data.getVillagerId(),
                    foundOres,
                    bestOre,
                    Math.sqrt(nearestDistance)
            );
        }

        return bestOre;
    }

    // Búsqueda autónoma: descubre minerales sin extraerlos.
    public int discoverNearbyOres(
            ServerLevel level,
            BlockPos villagerPosition,
            VillagerData data
    ) {

        if (level == null || villagerPosition == null || data == null) {
            return 0;
        }

        int discoveredOres = 0;

        for (BlockPos position : BlockPos.betweenClosed(
                villagerPosition.offset(
                        -SEARCH_RADIUS,
                        -SEARCH_RADIUS,
                        -SEARCH_RADIUS
                ),
                villagerPosition.offset(
                        SEARCH_RADIUS,
                        SEARCH_RADIUS,
                        SEARCH_RADIUS
                )
        )) {

            if (!isOre(level, position)) {
                continue;
            }

            if (data.isOreDepleted(position)) {
                continue;
            }

            // rememberOre devuelve true solo si es un descubrimiento nuevo.
            boolean discovered = data.rememberOre(position.immutable());

            if (discovered) {

                data.learnFromJob(
                        com.intelligentvillagers.ai.DecisionManager.Action.MINING,
                        true
                );

                discoveredOres++;

                IntelligentVillagers.LOGGER.info(
                        "NUEVO MINERAL DESCUBIERTO: Aldeano {} | Posición: {} | Conocimiento minero: {}",
                        data.getVillagerId(),
                        position,
                        data.getMemory().remember("mining")
                );
            }
        }

        return discoveredOres;
    }

    private boolean isOre(ServerLevel level, BlockPos position) {

        var block = level.getBlockState(position).getBlock();

        return block == Blocks.COAL_ORE
                || block == Blocks.DEEPSLATE_COAL_ORE
                || block == Blocks.IRON_ORE
                || block == Blocks.DEEPSLATE_IRON_ORE
                || block == Blocks.GOLD_ORE
                || block == Blocks.DEEPSLATE_GOLD_ORE
                || block == Blocks.COPPER_ORE
                || block == Blocks.DEEPSLATE_COPPER_ORE
                || block == Blocks.DIAMOND_ORE
                || block == Blocks.DEEPSLATE_DIAMOND_ORE
                || block == Blocks.EMERALD_ORE
                || block == Blocks.DEEPSLATE_EMERALD_ORE
                || block == Blocks.LAPIS_ORE
                || block == Blocks.DEEPSLATE_LAPIS_ORE
                || block == Blocks.REDSTONE_ORE
                || block == Blocks.DEEPSLATE_REDSTONE_ORE;
    }
}
