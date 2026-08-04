package com.Gitex.Katapult.server;

import com.Gitex.Katapult.network.ModCheckPayload;
import com.Gitex.Katapult.network.ResourcePackPayload;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = "katapult")
public class ServerHandler {

    private static final String ANSI_RESET = "\u001B[0m";
    private static final String ANSI_CYAN = "\u001B[1;36m";
    private static final String ANSI_YELLOW = "\u001B[33m";
    private static final String ANSI_GRAY = "\u001B[90m";

    private static final Map<UUID, String> PLAYER_PACKS = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        WhitelistManager.generateAndLoadWhitelist();
        KatapultConfig.loadConfig();
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PLAYER_PACKS.remove(event.getEntity().getUUID());
    }

    public static void handlePayloadOnServer(final ModCheckPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                String rawMods = payload.rawModsData();
                String[] activeFiles = rawMods.split(";");

                for (String fileEntry : activeFiles) {
                    if (fileEntry.isEmpty()) continue;

                    String[] parts = fileEntry.split("=");
                    String fileName = parts[0];
                    String clientSha256 = parts.length > 1 ? parts[1].toLowerCase() : "";

                    if (clientSha256.isEmpty()) continue;

                    if (!WhitelistManager.ALLOWED_SHA256.contains(clientSha256)) {
                        String cleanModName = formatModName(fileName);

                        player.connection.disconnect(
                                Component.literal("§c[Katapult] Connexion refusée.\nLe mod suivant n'est pas autorisé ou a été modifié :\n§e" + cleanModName)
                        );
                        return;
                    }
                }
            }
        });
    }

    public static void handleResourcePackPayloadOnServer(final ResourcePackPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                PLAYER_PACKS.put(player.getUUID(), payload.rawPacksData());
                validatePlayerPacks(player, payload.rawPacksData());
            }
        });
    }

    private static boolean validatePlayerPacks(ServerPlayer player, String rawPacks) {
        String[] packEntries = rawPacks.split(";");
        List<String> customPacks = new ArrayList<>();

        for (String entry : packEntries) {
            if (entry.isEmpty()) continue;

            String[] parts = entry.split("=", 3);
            String packId = parts[0];
            String packName = parts.length > 1 ? parts[1] : packId;
            String sha256 = parts.length > 2 ? parts[2].toLowerCase() : "unknown";

            if (packId.startsWith("file/")) {
                String cleanName = packName.replaceAll("(?i)§[0-9a-fk-or]", "").trim();

                if (!KatapultConfig.ALLOW_CUSTOM_RESOURCE_PACKS) {
                    boolean isWhitelisted = KatapultConfig.ALLOWED_TEXTURE_SHA256.contains(sha256);

                    if (!isWhitelisted) {
                        player.connection.disconnect(
                                Component.literal("§c[Katapult] Connexion refusée.\nLe pack de textures suivant n'est pas autorisé ou a été modifié :\n§e" + cleanName)
                        );
                        return false;
                    }
                }

                customPacks.add(cleanName);
            }
        }

        String playerName = player.getScoreboardName();
        if (customPacks.isEmpty()) {
            System.out.println("[Katapult] Resource Packs de " + ANSI_CYAN + playerName + ANSI_RESET + " : " + ANSI_GRAY + "Aucun pack personnalisé." + ANSI_RESET);
        } else {
            System.out.println("[Katapult] Resource Packs de " + ANSI_CYAN + playerName + ANSI_RESET + " (" + customPacks.size() + " actif(s)) :");
            for (String pack : customPacks) {
                System.out.println("  └─ " + ANSI_YELLOW + pack + ANSI_RESET);
            }
        }
        return true;
    }

    public static void checkAllOnlinePlayers(MinecraftServer server) {
        if (server == null) return;
        System.out.println("[Katapult] Vérification immédiate de tous les joueurs en ligne...");

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            String rawPacks = PLAYER_PACKS.getOrDefault(player.getUUID(), "");
            if (!rawPacks.isEmpty()) {
                validatePlayerPacks(player, rawPacks);
            }
        }
    }

    private static String formatModName(String fileName) {
        if (fileName == null || fileName.isEmpty()) return "Inconnu";

        String name = fileName.replaceAll("(?i)\\.jar$", "");
        name = name.replaceAll("(?i)[-_](neoforge|forge|fabric|quilt).*", "");
        name = name.replaceAll("[-_](v?\\d+).*", "");
        name = name.replaceAll("\\+.*", "");

        return name.trim();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("reloadwhitelist")
                        .requires(source -> source.hasPermission(4))
                        .executes(context -> {
                            WhitelistManager.generateAndLoadWhitelist();
                            KatapultConfig.loadConfig();

                            int totalMods = WhitelistManager.ALLOWED_SHA256.size();
                            int totalTextures = KatapultConfig.getTexturePackCount();

                            context.getSource().sendSuccess(
                                    () -> Component.literal("§a[Katapult] Whitelists rechargées avec succès !\n" +
                                            "§7└─ §e" + totalMods + " §7mod(s) autorisés\n" +
                                            "§7└─ §e" + totalTextures + " §7pack(s) de texture autorisés"),
                                    true
                            );
                            return 1;
                        })
        );

        dispatcher.register(
                Commands.literal("allowcustompacks")
                        .requires(source -> source.hasPermission(4))
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(context -> {
                                    boolean allow = BoolArgumentType.getBool(context, "enabled");

                                    KatapultConfig.setAllowCustomResourcePacks(allow);

                                    String statusMessage = allow ? "§aAUTORISÉS" : "§cDÉSACTIVÉS (Whitelist requise)";
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("§a[Katapult] Resource Packs custom : " + statusMessage),
                                            true
                                    );

                                    checkAllOnlinePlayers(context.getSource().getServer());

                                    return 1;
                                }))
        );
    }
}