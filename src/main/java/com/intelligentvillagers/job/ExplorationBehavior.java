
package com.intelligentvillagers.job;

import com.intelligentvillagers.entity.VillagerData;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Random;

public class ExplorationBehavior {

    private static final int MIN_DISTANCE = 8;
    private static final int MAX_DISTANCE = 16;
    private static final int MAX_ATTEMPTS = 40;

    private final Random random = new Random();

    public BlockPos findExplorationTarget(
            ServerLevel level,
            Villager villager,
            VillagerData data
    ) {

        if (level == null || villager == null || data == null) {
            return null;
        }

        BlockPos origin = villager.blockPosition();

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {

            double angle = random.nextDouble() * Math.PI * 2;

            int distance = MIN_DISTANCE
                    + random.nextInt(MAX_DISTANCE - MIN_DISTANCE + 1);

            int x = origin.getX()
                    + (int) Math.round(Math.cos(angle) * distance);

            int z = origin.getZ()
                    + (int) Math.round(Math.sin(angle) * distance);

            int y = level.getHeight(
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    x,
                    z
            );

            BlockPos target = new BlockPos(x, y, z);

            // Evitar zonas que el aldeano ya exploró.
            if (data.hasExploredArea(target)) {
                continue;
            }

            if (isSafePosition(level, target)) {
                return target;
            }
        }

        return null;
    }

    private boolean isSafePosition(
            ServerLevel level,
            BlockPos position
    ) {

        BlockState ground = level.getBlockState(position.below());
        BlockState feet = level.getBlockState(position);
        BlockState head = level.getBlockState(position.above());

        return ground.blocksMotion()
                && feet.getCollisionShape(level, position).isEmpty()
                && head.getCollisionShape(level, position.above()).isEmpty();
    }
}

