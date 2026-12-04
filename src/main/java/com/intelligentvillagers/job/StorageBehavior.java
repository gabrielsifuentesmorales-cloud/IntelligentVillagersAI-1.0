
package com.intelligentvillagers.job;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public class StorageBehavior {

    private static final int SEARCH_RADIUS = 16;

    public BlockPos findNearbyStorage(
            ServerLevel level,
            BlockPos villagerPosition
    ) {

        if (level == null || villagerPosition == null) {
            return null;
        }

        BlockPos closestStorage = null;
        double closestDistance = Double.MAX_VALUE;

        for (BlockPos position :
                BlockPos.betweenClosed(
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

            var block = level.getBlockState(position).getBlock();

            if (block == Blocks.CHEST
                    || block == Blocks.TRAPPED_CHEST) {

                double distance = position.distToCenterSqr(
                        villagerPosition.getX(),
                        villagerPosition.getY(),
                        villagerPosition.getZ()
                );

                if (distance < closestDistance) {
                    closestDistance = distance;
                    closestStorage = position.immutable();
                }
            }
        }

        return closestStorage;
    }
}

