package com.wjx.neoforge.projectexa.events;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** A single ray's view of the world, including neighbor reads made by block shapes. */
final class SunExposureRay implements BlockGetter {
    private final ServerLevel level;
    private LevelChunk lastChunk;

    private SunExposureRay(ServerLevel level) {
        this.level = level;
    }

    static Block pick(ServerPlayer player) {
        Vec3 from = player.getEyePosition(0.0F);
        Vec3 to = from.add(player.getViewVector(0.0F).scale(10.0));
        SunExposureRay ray = new SunExposureRay(player.serverLevel());
        ClipContext context = new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);
        return BlockGetter.traverseBlocks(from, to, context, ray::checkBlock, ignored -> Blocks.AIR);
    }

    @Nullable
    private Block checkBlock(ClipContext context, BlockPos pos) {
        LevelChunk chunk = loadedChunk(pos);
        // Only null continues traversal. An unloaded chunk ends the ray as a miss.
        if (chunk == null) return Blocks.AIR;
        BlockState state = chunk.getBlockState(pos);
        if (state.isAir()) return null;
        BlockHitResult hit = context.getBlockShape(state, this, pos).clip(context.getFrom(), context.getTo(), pos);
        return hit != null && hit.getType() == HitResult.Type.BLOCK ? state.getBlock() : null;
    }

    @Nullable
    private LevelChunk loadedChunk(BlockPos pos) {
        int x = SectionPos.blockToSectionCoord(pos.getX());
        int z = SectionPos.blockToSectionCoord(pos.getZ());
        if (lastChunk == null || lastChunk.getPos().x != x || lastChunk.getPos().z != z) {
            lastChunk = level.getChunkSource().getChunkNow(x, z);
        }
        return lastChunk;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        LevelChunk chunk = loadedChunk(pos);
        return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        LevelChunk chunk = loadedChunk(pos);
        return chunk == null ? null : chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.CHECK);
    }

    @Override
    public int getHeight() {
        return level.getHeight();
    }

    @Override
    public int getMinBuildHeight() {
        return level.getMinBuildHeight();
    }
}
