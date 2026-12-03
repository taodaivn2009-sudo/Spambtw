package com.serverspawn.mixin;

import com.serverspawn.SetSpawnCommand;
import net.minecraft.src.CommandHandler;
import net.minecraft.src.ServerCommandManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommandManager.class)
public abstract class ServerCommandManagerMixin extends CommandHandler {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void serverspawn$registerSetSpawnCommand(CallbackInfo ci) {
        this.registerCommand(new SetSpawnCommand());
    }
}
