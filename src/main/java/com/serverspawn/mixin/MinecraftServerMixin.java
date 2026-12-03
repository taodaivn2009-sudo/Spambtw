package com.serverspawn.mixin;

import com.serverspawn.ServerSpawnConfig;
import com.serverspawn.ServerSpawnHelper;
import java.io.File;
import net.minecraft.server.MinecraftServer;
import net.minecraft.src.WorldType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Shadow
    protected abstract File getDataDirectory();

    @Inject(method = "loadAllWorlds(Ljava/lang/String;Ljava/lang/String;JLnet/minecraft/src/WorldType;Ljava/lang/String;)V", at = @At("RETURN"))
    private void serverspawn$loadConfigOnWorldStart(
            String saveName,
            String worldNameIn,
            long seed,
            WorldType worldType,
            String generatorOptions,
            CallbackInfo ci
    ) {
        ServerSpawnConfig config = ServerSpawnConfig.getInstance();
        config.load(this.getDataDirectory());
        if (config.isEnabled()) {
            ServerSpawnHelper.syncOverworldSpawn(
                    (MinecraftServer) (Object) this,
                    config.getX(),
                    config.getY(),
                    config.getZ(),
                    false
            );
        }
    }
}
