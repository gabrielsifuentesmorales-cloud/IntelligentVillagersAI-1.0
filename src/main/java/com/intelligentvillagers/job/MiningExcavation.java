
package com.intelligentvillagers.job;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MiningExcavation {

    private static final double MAX_EXCAVATION_DISTANCE = 4.5;

    // Identificar los bloques que el aldeano puede excavar.
    public boolean canExcavate(
            ServerLevel level,
            BlockPos position
    ) {

        if (level == null || position == null) {
            return false;
        }

        var block = level.getBlockState(position).getBlock();

        return block == Blocks.STONE
                || block == Blocks.DIRT
                || block == Blocks.GRASS_BLOCK
                || block == Blocks.COARSE_DIRT
                || block == Blocks.ROOTED_DIRT
                || block == Blocks.GRAVEL
                || block == Blocks.ANDESITE
                || block == Blocks.DIORITE
                || block == Blocks.GRANITE
                || block == Blocks.DEEPSLATE
                || block == Blocks.COBBLED_DEEPSLATE
                || block == Blocks.TUFF
                || block == Blocks.CALCITE
                || block == Blocks.DRIPSTONE_BLOCK
                || block == Blocks.SAND
                || block == Blocks.RED_SAND
                || block == Blocks.SANDSTONE
                || block == Blocks.RED_SANDSTONE
                || block == Blocks.CLAY
                || block == Blocks.MUD
                || block == Blocks.PACKED_MUD
                || block == Blocks.COBBLESTONE;
    }

    // Buscar el primer bloque que obstruye el camino visual al mineral.
    public BlockPos findObstruction(
            ServerLevel level,
            Villager villager,
            BlockPos orePosition
    ) {

        if (level == null || villager == null || orePosition == null) {
            return null;
        }

        Vec3 eyePosition = villager.getEyePosition();
        Vec3 oreCenter = orePosition.getCenter();

        BlockHitResult hit = level.clip(
                new ClipContext(
                        eyePosition,
                        oreCenter,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        villager
                )
        );

        if (hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }

        BlockPos obstruction = hit.getBlockPos();

        // No excavar el propio mineral.
        if (obstruction.equals(orePosition)) {
            return null;
        }

        double distance = eyePosition.distanceToSqr(
                obstruction.getCenter()
        );

        if (distance > MAX_EXCAVATION_DISTANCE
                * MAX_EXCAVATION_DISTANCE) {
            return null;
        }

        if (!canExcavate(level, obstruction)) {
            return null;
        }

        return obstruction.immutable();
    }

    // Excavar un único bloque y generar sus recursos.
    public boolean excavateBlock(
            ServerLevel level,
            Villager villager,
            BlockPos position
    ) {

        if (level == null || villager == null || position == null) {
            return false;
        }

        if (!villager.isAlive() || villager.isRemoved()) {
            return false;
        }

        if (!canExcavate(level, position)) {
            return false;
        }

        double distance = villager.getEyePosition()
                .distanceToSqr(position.getCenter());

        if (distance > MAX_EXCAVATION_DISTANCE
                * MAX_EXCAVATION_DISTANCE) {
            return false;
        }

        return level.destroyBlock(
                position,
                true,
                villager
        );
    }
}