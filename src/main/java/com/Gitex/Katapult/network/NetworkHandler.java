package com.Gitex.Katapult.network;

import com.Gitex.Katapult.server.ServerHandler;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class NetworkHandler {

    public static void register(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");

        //verif mods
        registrar.playToServer(
                ModCheckPayload.TYPE,
                ModCheckPayload.STREAM_CODEC,
                ServerHandler::handlePayloadOnServer
        );

        //liste ResourcePacks
        registrar.playToServer(
                ResourcePackPayload.TYPE,
                ResourcePackPayload.STREAM_CODEC,
                ServerHandler::handleResourcePackPayloadOnServer
        );
    }
}