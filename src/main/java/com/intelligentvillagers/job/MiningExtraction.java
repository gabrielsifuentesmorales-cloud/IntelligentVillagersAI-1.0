package com.intelligentvillagers.job;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MiningExtraction {

    private static final double MAX_DISTANCE = 3.0;

    // Comprobar si el bloque es una mena compatible
    public boolean canExtract(
            ServerLevel level,
            BlockPos position
    ) {

        if (level == null || position == null) {
            return false;
        }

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

    // Comprobar si el aldeano puede ver el mineral
    public boolean hasLineOfSight(
            ServerLevel level,
            Villager villager,
            BlockPos position
    ) {

        if (level == null || villager == null || position == null) {
            return false;
        }

        Vec3 eyePosition = villager.getEyePosition();
        Vec3 oreCenter = position.getCenter();

        BlockHitResult hit = level.clip(
                new ClipContext(
                        eyePosition,
                        oreCenter,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        villager
                )
        );

        return hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(position);
    }

    // Extraer el mineral desde una posición cercana
    public boolean extractOre(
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

        if (!canExtract(level, position)) {
            return false;
        }

        double distance = villager.getEyePosition()
                .distanceToSqr(position.getCenter());

        if (distance > MAX_DISTANCE * MAX_DISTANCE) {
            return false;
        }

        if (!hasLineOfSight(level, villager, position)) {
            return false;
        }

        return level.destroyBlock(
                position,
                true,
                villager
        );
    }
}