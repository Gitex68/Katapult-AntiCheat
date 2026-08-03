package com.Gitex.Katapult.client;

import com.Gitex.Katapult.network.ModCheckPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.fml.loading.moddiscovery.ModInfo;
import net.neoforged.neoforgespi.language.IModInfo;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;

@EventBusSubscriber(modid = "katapult", value = Dist.CLIENT)
public class ClientHandler {

    @SubscribeEvent
    public static void onClientJoin(ClientPlayerNetworkEvent.LoggingIn event) {
        StringBuilder modsData = new StringBuilder();

        for (IModInfo mod : ModList.get().getMods()) {
            String modId = mod.getModId();
            if (modId.equals("minecraft") || modId.equals("neoforge")) continue;

            Path path = mod.getOwningFile().getFile().getFilePath();
            String sha256 = getFileSha256(path);

            modsData.append(modId).append("=").append(sha256).append(";");
        }

        // Transmission serveur moment connexion
        PacketDistributor.sendToServer(new ModCheckPayload(modsData.toString()));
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