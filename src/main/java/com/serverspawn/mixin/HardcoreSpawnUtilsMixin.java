package com.serverspawn.mixin;

import btw.util.hardcorespawn.HardcoreSpawnUtils;
import com.serverspawn.ServerSpawnHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.src.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = HardcoreSpawnUtils.class, remap = false)
public abstract class HardcoreSpawnUtilsMixin {
    @Shadow
    private static void countDeath(EntityPlayerMP oldPlayer, EntityPlayerMP newPlayer) {
        throw new AssertionError();
    }

    @Inject(method = "handleInitialSpawn", at = @At("HEAD"), cancellable = true)
    private static void serverspawn$disableInitialHardcoreSpawn(
            MinecraftServer server,
            EntityPlayerMP player,
            CallbackInfo ci
    ) {
        // Completely disable BTW initial Hardcore Spawn scatter
        ci.cancel();
    }

    @Inject(method = "handleHardcoreSpawn", at = @At("HEAD"), cancellable = true)
    private static void serverspawn$disableHardcoreRespawn(
            MinecraftServer server,
            EntityPlayerMP oldPlayer,
            EntityPlayerMP newPlayer,
            CallbackInfo ci
    ) {
        if (!oldPlayer.playerConqueredTheEnd) {
            countDeath(oldPlayer, newPlayer);
        }

        // Place player at configured global server spawn (or Overworld WorldSpawn if unset),
        // skipping BTW Hardcore Spawn scatter and chat messages completely.
        ServerSpawnHelper.applyConfiguredOrWorldSpawn(server, newPlayer);
        ci.cancel();
    }
}
