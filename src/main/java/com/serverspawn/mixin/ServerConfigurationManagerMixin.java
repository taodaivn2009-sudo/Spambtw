package com.serverspawn.mixin;

import com.serverspawn.ServerSpawnConfig;
import com.serverspawn.ServerSpawnHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.src.EntityPlayerMP;
import net.minecraft.src.NBTTagCompound;
import net.minecraft.src.ServerConfigurationManager;
import net.minecraft.src.WorldServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerConfigurationManager.class)
public abstract class ServerConfigurationManagerMixin {
    @Shadow
    @Final
    private MinecraftServer mcServer;

    @Redirect(
            method = "initializeConnectionToPlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/src/ServerConfigurationManager;readPlayerDataFromFile(Lnet/minecraft/src/EntityPlayerMP;)Lnet/minecraft/src/NBTTagCompound;"
            )
    )
    private NBTTagCompound serverspawn$applySpawnOnFirstJoin(ServerConfigurationManager instance, EntityPlayerMP player) {
        NBTTagCompound playerData = instance.readPlayerDataFromFile(player);
        if (playerData == null && ServerSpawnConfig.getInstance().isEnabled()) {
            WorldServer overworld = this.mcServer.worldServerForDimension(0);
            if (overworld != null) {
                ServerSpawnHelper.applyServerSpawn(overworld, player);
            }
        }
        return playerData;
    }

    @Redirect(
            method = "respawnPlayer(Lnet/minecraft/class_798;IZ)Lnet/minecraft/class_798;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/class_798;hasRespawnCoordinates()Z",
                    remap = false
            ),
            remap = false
    )
    private boolean serverspawn$checkOverrideBed(EntityPlayerMP oldPlayer) {
        if (ServerSpawnConfig.getInstance().isOverrideBed()) {
            return false;
        }
        return oldPlayer.getBedLocation() != null;
    }

    @Inject(
            method = "respawnPlayer(Lnet/minecraft/class_798;IZ)Lnet/minecraft/class_798;",
            at = @At("RETURN"),
            remap = false
    )
    private void serverspawn$applySpawnOnEndPortalReturn(
            EntityPlayerMP oldPlayer,
            int dimension,
            boolean alive,
            CallbackInfoReturnable<EntityPlayerMP> cir
    ) {
        if (alive && ServerSpawnConfig.getInstance().isEnabled()) {
            EntityPlayerMP newPlayer = cir.getReturnValue();
            if (newPlayer != null && newPlayer.dimension == 0) {
                WorldServer overworld = this.mcServer.worldServerForDimension(0);
                if (overworld != null) {
                    ServerSpawnHelper.applyServerSpawn(overworld, newPlayer);
                    if (newPlayer.playerNetServerHandler != null) {
                        newPlayer.playerNetServerHandler.setPlayerLocation(
                                newPlayer.posX,
                                newPlayer.posY,
                                newPlayer.posZ,
                                newPlayer.rotationYaw,
                                newPlayer.rotationPitch
                        );
                    }
                }
            }
        }
    }
}
