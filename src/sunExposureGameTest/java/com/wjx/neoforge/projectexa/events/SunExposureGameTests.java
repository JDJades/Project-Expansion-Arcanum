package com.wjx.neoforge.projectexa.events;

import com.mojang.authlib.GameProfile;
import com.wjx.neoforge.projectexa.Main;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static com.wjx.neoforge.projectexa.registries.Blocks.COMPACT_SUN;

@GameTestHolder(Main.MOD_ID)
@PrefixGameTestTemplate(false)
public class SunExposureGameTests {
    private static void lookEast(FakePlayer player, BlockPos target, double distance) {
        player.moveTo(target.getX() - distance, target.getY() + 0.5 - player.getEyeHeight(), target.getZ() + 0.5, -90, 0);
        player.yHeadRotO = player.yHeadRot = -90;
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void stopsAtUnloadedChunk(GameTestHelper helper) {
        var level = helper.getLevel();
        var chunks = level.getChunkSource();
        var origin = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        int edge = origin.x;
        while (edge < origin.x + 64 && chunks.getChunkNow(edge + 1, origin.z) != null) edge++;
        var target = new ChunkPos(edge, origin.z).getBlockAt(12, level.getMaxBuildHeight() - 8, 8);
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "sun-test"));
        lookEast(player, target, 2.5);

        helper.assertTrue(chunks.getChunkNow(edge, origin.z) != null, "Start chunk must be loaded");
        helper.assertTrue(chunks.getChunkNow(edge + 1, origin.z) == null, "Expected an unloaded neighbor");
        helper.assertTrue(SunExposureRay.pick(player) == Blocks.AIR, "Unloaded chunk should end the ray as a miss");
        helper.assertTrue(chunks.getChunkNow(edge + 1, origin.z) == null, "Ray loaded the neighboring chunk");

        level.setBlock(target, COMPACT_SUN.get().defaultBlockState(), 2);
        try {
            helper.assertTrue(SunExposureRay.pick(player) == COMPACT_SUN.get(), "Sun before the boundary should be visible");
            helper.assertTrue(chunks.getChunkNow(edge + 1, origin.z) == null, "Hit loaded the neighboring chunk");
        } finally {
            level.setBlock(target, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void respectsRangeAndOcclusion(GameTestHelper helper) {
        var level = helper.getLevel();
        var target = helper.absolutePos(BlockPos.ZERO).atY(level.getMaxBuildHeight() - 8);
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "sun-range"));
        level.setBlock(target, COMPACT_SUN.get().defaultBlockState(), 2);
        try {
            lookEast(player, target, 10.5);
            helper.assertTrue(SunExposureRay.pick(player) == Blocks.AIR, "Beyond ten blocks should miss");
            lookEast(player, target, 9.5);
            helper.assertTrue(SunExposureRay.pick(player) == COMPACT_SUN.get(), "Unobstructed sun should be visible");
            level.setBlock(target.west(2), Blocks.STONE.defaultBlockState(), 2);
            helper.assertTrue(SunExposureRay.pick(player) == Blocks.STONE, "Solid block must occlude the sun");
        } finally {
            level.setBlock(target.west(2), Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(target, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }
}
