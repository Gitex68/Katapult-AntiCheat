package com.Gitex.Katapult.client;

import com.Gitex.Katapult.network.ResourcePackPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;

public class ClientResourcePackHandler {

    @EventBusSubscriber(modid = "katapult", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
    public static class GameEvents {
        @SubscribeEvent
        public static void onClientJoin(ClientPlayerNetworkEvent.LoggingIn event) {
            sendPackListToServer();
        }
    }

    @EventBusSubscriber(modid = "katapult", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class ModEvents {
        @SubscribeEvent
        public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) (ResourceManager resourceManager) -> {
                if (Minecraft.getInstance().player != null && Minecraft.getInstance().getConnection() != null) {
                    sendPackListToServer();
                }
            });
        }
    }

    public static void sendPackListToServer() {
        var repository = Minecraft.getInstance().getResourcePackRepository();
        File resourcePacksFolder = new File(Minecraft.getInstance().gameDirectory, "resourcepacks");

        StringBuilder packData = new StringBuilder();

        for (var pack : repository.getSelectedPacks()) {
            String packId = pack.getId(); // Ex: "file/MyPack.zip"
            String packTitle = pack.getTitle().getString();
            String sha256 = "UNKNOWN";

            if (packId.startsWith("file/")) {
                String fileName = packId.replace("file/", "").trim();
                File packFile = new File(resourcePacksFolder, fileName);

                if (packFile.exists() && packFile.isFile()) {
                    sha256 = getFileSha256(packFile.toPath());
                }
            }

            packData.append(packId).append("=").append(packTitle).append("=").append(sha256).append(";");
        }

        PacketDistributor.sendToServer(new ResourcePackPayload(packData.toString()));
    }

    private static String getFileSha256(Path path) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream is = Files.newInputStream(path);
                 DigestInputStream dis = new DigestInputStream(is, digest)) {
                byte[] buffer = new byte[8192];
                while (dis.read(buffer) != -1) {}
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : digest.digest()) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "UNKNOWN";
        }
    }
}