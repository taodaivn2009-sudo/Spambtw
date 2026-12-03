package com.serverspawn;

import net.fabricmc.api.DedicatedServerModInitializer;

public class ServerSpawnMod implements DedicatedServerModInitializer {
    public static final String MOD_ID = "serverspawn";

    @Override
    public void onInitializeServer() {
        ServerSpawnConfig.getInstance().load(null);
        System.out.println("[ServerSpawn] Initialized server-side BTW CE 3.1.1 spawn controller (Hardcore Spawn disabled).");
    }
}
