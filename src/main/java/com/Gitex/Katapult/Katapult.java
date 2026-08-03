package com.Gitex.Katapult;

import com.Gitex.Katapult.network.NetworkHandler;
import com.Gitex.Katapult.server.WhitelistManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLDedicatedServerSetupEvent;

@Mod("katapult")
public class Katapult {

    public Katapult(IEventBus modEventBus) {
        modEventBus.addListener(NetworkHandler::register);

        modEventBus.addListener(this::onServerSetup);
    }

    private void onServerSetup(FMLDedicatedServerSetupEvent event) {
        WhitelistManager.generateAndLoadWhitelist();
    }
}