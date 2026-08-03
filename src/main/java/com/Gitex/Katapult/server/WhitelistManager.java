package com.Gitex.Katapult.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.moddiscovery.ModInfo;
import net.neoforged.neoforgespi.language.IModInfo;

import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Set;

public class WhitelistManager {

    private static final File CONFIG_FILE = new File("config/allowed_mods_whitelist.json");
    public static final Set<String> ALLOWED_SHA256 = new HashSet<>();

    public static void generateAndLoadWhitelist() {
        JsonObject rootJson = new JsonObject();
        JsonArray modsArray = new JsonArray();
        ALLOWED_SHA256.clear();

        // 1. Empreintes mods serveur
        for (IModInfo mod : ModList.get().getMods()) {
            String modId = mod.getModId();
            if (modId.equals("minecraft") || modId.equals("neoforge")) continue;

            Path path = mod.getOwningFile().getFile().getFilePath();
            String sha256 = getFileSha256(path);

            if (!sha256.equals("UNKNOWN")) {
                ALLOWED_SHA256.add(sha256.toLowerCase());

                JsonObject modObj = new JsonObject();
                modObj.addProperty("id", modId);
                modObj.addProperty("sha256", sha256);
                modsArray.add(modObj);
            }
        }

        // 2. Empreintes mods client optionnels enregistrés dans /config/client_optional_mods/
        File clientModsFolder = new File("config/client_optional_mods");
        if (!clientModsFolder.exists()) {
            clientModsFolder.mkdirs();
        }

        File[] optionalFiles = clientModsFolder.listFiles((dir, name) -> name.endsWith(".jar"));
        if (optionalFiles != null) {
            for (File jar : optionalFiles) {
                String sha256 = getFileSha256(jar.toPath());
                if (!sha256.equals("UNKNOWN")) {
                    ALLOWED_SHA256.add(sha256.toLowerCase());

                    JsonObject modObj = new JsonObject();
                    modObj.addProperty("id", jar.getName() + " (Optionnel Client)");
                    modObj.addProperty("sha256", sha256);
                    modsArray.add(modObj);
                }
            }
        }

        rootJson.add("allowed_mods", modsArray);

        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            gson.toJson(rootJson, writer);
            System.out.println("[Katapult] Whitelist rechargée : " + ALLOWED_SHA256.size() + " mods autorisés.");
        } catch (Exception e) {
            e.printStackTrace();
        }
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