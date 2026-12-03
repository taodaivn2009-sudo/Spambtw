package com.serverspawn;

import net.minecraft.server.MinecraftServer;
import net.minecraft.src.Block;
import net.minecraft.src.ChunkCoordinates;
import net.minecraft.src.EntityPlayerMP;
import net.minecraft.src.Material;
import net.minecraft.src.Packet6SpawnPosition;
import net.minecraft.src.World;
import net.minecraft.src.WorldInfo;
import net.minecraft.src.WorldServer;

public final class ServerSpawnHelper {
    private ServerSpawnHelper() {
    }

    public static void applyConfiguredOrWorldSpawn(MinecraftServer server, EntityPlayerMP player) {
        WorldServer overworld = server.worldServerForDimension(0);
        if (overworld == null) {
            return;
        }

        ServerSpawnConfig config = ServerSpawnConfig.getInstance();
        if (config.isEnabled()) {
            applyExactSpawn(overworld, player, config.getX(), config.getY(), config.getZ(), config.getYaw(), config.getPitch());
        } else {
            ChunkCoordinates worldSpawn = overworld.getSpawnPoint();
            applyExactSpawn(overworld, player, worldSpawn.posX + 0.5, worldSpawn.posY, worldSpawn.posZ + 0.5, 0.0F, 0.0F);
        }
    }

    public static void applyServerSpawn(WorldServer overworld, EntityPlayerMP player) {
        ServerSpawnConfig config = ServerSpawnConfig.getInstance();
        if (!config.isEnabled() || overworld == null || player == null) {
            return;
        }
        applyExactSpawn(overworld, player, config.getX(), config.getY(), config.getZ(), config.getYaw(), config.getPitch());
    }

    public static void applyExactSpawn(WorldServer world, EntityPlayerMP player, double x, double y, double z, float yaw, float pitch) {
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);

        // Ensure target chunk is loaded before checking blocks or placing the player
        world.getChunkProvider().loadChunk(blockX >> 4, blockZ >> 4);

        double safeY = findSafeY(world, player, x, y, z, yaw, pitch);

        player.setLocationAndAngles(x, safeY, z, yaw, pitch);
        player.prevRotationYaw = yaw;
        player.prevRotationPitch = pitch;
        player.motionX = 0.0;
        player.motionY = 0.0;
        player.motionZ = 0.0;
        player.fallDistance = 0.0F;
    }

    /**
     * Smart indoor-safe Y check:
     * Only shifts Y upward if the feet block (x, y, z) or head block (x, y+1, z)
     * is obstructed by a solid block (or player bounding box collides).
     * If both spaces are clear, preserves the exact saved Y so spawns inside roofed
     * buildings stay indoors instead of getting pushed onto the roof.
     */
    private static double findSafeY(WorldServer world, EntityPlayerMP player, double x, double y, double z, float yaw, float pitch) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int maxHeight = world.getHeight();

        double candidateY = Math.max(1.0, Math.min(y, maxHeight - 2));
        while (candidateY < maxHeight - 1) {
            int by = (int) Math.floor(candidateY);
            boolean feetSolid = isSolidObstruction(world, bx, by, bz);
            boolean headSolid = isSolidObstruction(world, bx, by + 1, bz);

            if (!feetSolid && !headSolid) {
                player.setLocationAndAngles(x, candidateY, z, yaw, pitch);
                if (world.getCollidingBoundingBoxes(player, player.boundingBox).isEmpty()) {
                    return candidateY;
                }
            }
            candidateY += 1.0;
        }
        return candidateY;
    }

    private static boolean isSolidObstruction(World world, int x, int y, int z) {
        if (y < 0 || y >= world.getHeight()) {
            return false;
        }
        int blockId = world.getBlockId(x, y, z);
        if (blockId <= 0 || blockId >= Block.blocksList.length) {
            return false;
        }
        Block block = Block.blocksList[blockId];
        if (block == null) {
            return false;
        }
        Material material = block.blockMaterial;
        if (material == null || !material.blocksMovement()) {
            return false;
        }
        return block.getCollisionBoundingBoxFromPool(world, x, y, z) != null;
    }

    public static void syncOverworldSpawn(MinecraftServer server, double x, double y, double z, boolean broadcastToPlayers) {
        if (server == null) {
            return;
        }
        WorldServer overworld = server.worldServerForDimension(0);
        if (overworld == null) {
            return;
        }

        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);

        WorldInfo worldInfo = overworld.getWorldInfo();
        if (worldInfo != null) {
            worldInfo.setSpawnPosition(ix, iy, iz);
        }

        if (broadcastToPlayers && server.getConfigurationManager() != null) {
            server.getConfigurationManager().sendPacketToAllPlayers(new Packet6SpawnPosition(ix, iy, iz));
        }
    }
}
