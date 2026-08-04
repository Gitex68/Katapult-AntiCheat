package com.Gitex.Katapult.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.neoforged.fml.loading.FMLPaths;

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

    private static final File CONFIG_DIR = new File("config/Katapult");
    private static final File CONFIG_FILE = new File(CONFIG_DIR, "allowed_mods_whitelist.json");
    private static final File CLIENT_MODS_FOLDER = new File(CONFIG_DIR, "client_optional_mods");
    public static final Set<String> ALLOWED_SHA256 = new HashSet<>();

    public static void generateAndLoadWhitelist() {
        if (!CONFIG_DIR.exists()) {
            CONFIG_DIR.mkdirs();
        }

        JsonObject rootJson = new JsonObject();
        JsonArray modsArray = new JsonArray();
        ALLOWED_SHA256.clear();

        // 1. Scan du dossier /mods/ du serveur
        Path serverModsDir = FMLPaths.MODSDIR.get();
        File[] serverJars = serverModsDir.toFile().listFiles((dir, name) -> name.toLowerCase().endsWith(".jar"));

        if (serverJars != null) {
            for (File jar : serverJars) {
                String sha256 = getFileSha256(jar.toPath());
                if (!sha256.equals("UNKNOWN") && ALLOWED_SHA256.add(sha256.toLowerCase())) {
                    JsonObject modObj = new JsonObject();
                    modObj.addProperty("file", jar.getName());
                    modObj.addProperty("sha256", sha256);
                    modsArray.add(modObj);
                }
            }
        }

        // 2. Scan du dossier /config/Katapult/client_optional_mods/
        if (!CLIENT_MODS_FOLDER.exists()) {
            CLIENT_MODS_FOLDER.mkdirs();
        }

        File[] optionalFiles = CLIENT_MODS_FOLDER.listFiles((dir, name) -> name.toLowerCase().endsWith(".jar"));
        if (optionalFiles != null) {
            for (File jar : optionalFiles) {
                String sha256 = getFileSha256(jar.toPath());
                if (!sha256.equals("UNKNOWN") && ALLOWED_SHA256.add(sha256.toLowerCase())) {
                    JsonObject modObj = new JsonObject();
                    modObj.addProperty("file", jar.getName() + " (Optionnel)");
                    modObj.addProperty("sha256", sha256);
                    modsArray.add(modObj);
                }
            }
        }

        rootJson.add("allowed_files", modsArray);

        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            gson.toJson(rootJson, writer);
            System.out.println("\u001B[32m[Katapult] Whitelist Mods rechargée : " + ALLOWED_SHA256.size() + " fichiers .jar autorisés.\u001B[0m");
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