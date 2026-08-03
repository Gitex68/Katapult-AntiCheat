package com.Gitex.Katapult.server;

import com.mojang.brigadier.CommandDispatcher;
import com.Gitex.Katapult.network.ModCheckPayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = "katapult")
public class ServerHandler {

    public static void handlePayloadOnServer(final ModCheckPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                String rawMods = payload.rawModsData();
                String[] activeMods = rawMods.split(";");

                for (String modEntry : activeMods) {
                    if (modEntry.isEmpty()) continue;

                    String[] parts = modEntry.split("=");
                    String modId = parts[0];
                    String clientSha256 = parts.length > 1 ? parts[1].toLowerCase() : "";

                    if (modId.equals("minecraft") || modId.equals("neoforge")) continue;

                    // Si empreinte pas dans whitelist -> Kick immédiat
                    if (!WhitelistManager.ALLOWED_SHA256.contains(clientSha256)) {
                        player.connection.disconnect(
                                Component.literal("§c[Katapult] Connexion refusée.\nLe mod '" + modId + "' n'est pas autorisé.")
                        );
                        return;
                    }
                }
            }
        });
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("reloadwhitelist")
                        .requires(source -> source.hasPermission(4))
                        .executes(context -> {
                            WhitelistManager.generateAndLoadWhitelist();
                            context.getSource().sendSuccess(
                                    () -> Component.literal("§a[Katapult] Whitelist rechargée avec succès !"),
                                    true
                            );
                            return 1;
                        })
        );
    }
}