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
        MinecraftServer server = (MinecraftServer) (Object) this;
        ServerSpawnConfig config = ServerSpawnConfig.getInstance();
        config.load(this.getDataDirectory());
        if (config.isEnabled()) {
            ServerSpawnHelper.syncOverworldSpawn(
                    server,
                    config.getX(),
                    config.getY(),
                    config.getZ(),
                    false
            );
            server.logInfo(String.format(
                    java.util.Locale.ROOT,
                    "[ServerSpawn] Loaded! Hardcore Spawn disabled. Global spawn: X=%.2f, Y=%.2f, Z=%.2f (override-bed=%s)",
                    config.getX(), config.getY(), config.getZ(), config.isOverrideBed()
            ));
        } else {
            server.logInfo("[ServerSpawn] Loaded! Hardcore Spawn disabled. Use 'setspawn <ten_nguoi_choi>' or 'setspawn <x> <y> <z>' to set global spawn.");
        }
    }
}
