package com.Gitex.Katapult.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Set;

public class KatapultConfig {

    private static final File CONFIG_DIR = new File("config/Katapult");
    private static final File CONFIG_FILE = new File(CONFIG_DIR, "katapult_config.json");
    private static final File TEXTURE_WHITELIST_FILE = new File(CONFIG_DIR, "allowed_textures_whitelist.json");
    private static final File TEXTURE_FOLDER = new File(CONFIG_DIR, "client_allow_texture");

    public static boolean ALLOW_CUSTOM_RESOURCE_PACKS = false; // Désactivé par défaut pour forcer la sécurité
    public static final Set<String> ALLOWED_TEXTURE_SHA256 = new HashSet<>();

    public static void loadConfig() {
        ALLOWED_TEXTURE_SHA256.clear();

        if (!CONFIG_DIR.exists()) CONFIG_DIR.mkdirs();
        if (!TEXTURE_FOLDER.exists()) TEXTURE_FOLDER.mkdirs();

        // 1. Scan du dossier client_allow_texture/ et calcul SHA-256
        JsonArray texturesArray = new JsonArray();
        File[] textureFiles = TEXTURE_FOLDER.listFiles((dir, name) -> name.toLowerCase().endsWith(".zip"));

        if (textureFiles != null) {
            for (File file : textureFiles) {
                String sha256 = getFileSha256(file.toPath());
                if (!sha256.equals("UNKNOWN")) {
                    ALLOWED_TEXTURE_SHA256.add(sha256.toLowerCase());

                    JsonObject obj = new JsonObject();
                    obj.addProperty("file", file.getName());
                    obj.addProperty("sha256", sha256);
                    texturesArray.add(obj);
                }
            }
        }

        saveTextureWhitelistJson(texturesArray);

        // 2. Gestion de katapult_config.json
        if (!CONFIG_FILE.exists()) {
            saveConfig();
        } else {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                if (json.has("allow_custom_resource_packs")) {
                    ALLOW_CUSTOM_RESOURCE_PACKS = json.get("allow_custom_resource_packs").getAsBoolean();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        System.out.println("\u001B[32m[Katapult] Initialisation Textures : " + getTexturePackCount() + " pack(s) autorisés. (Custom autorisés : " + ALLOW_CUSTOM_RESOURCE_PACKS + ")\u001B[0m");
    }

    public static void setAllowCustomResourcePacks(boolean allow) {
        ALLOW_CUSTOM_RESOURCE_PACKS = allow;
        saveConfig();
    }

    public static int getTexturePackCount() {
        if (!TEXTURE_FOLDER.exists()) return 0;
        File[] files = TEXTURE_FOLDER.listFiles((dir, name) -> name.toLowerCase().endsWith(".zip"));
        return files != null ? files.length : 0;
    }

    private static void saveConfig() {
        JsonObject json = new JsonObject();
        json.addProperty("allow_custom_resource_packs", ALLOW_CUSTOM_RESOURCE_PACKS);

        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            gson.toJson(json, writer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void saveTextureWhitelistJson(JsonArray texturesArray) {
        JsonObject rootJson = new JsonObject();
        rootJson.add("allowed_textures", texturesArray);

        try (FileWriter writer = new FileWriter(TEXTURE_WHITELIST_FILE)) {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            gson.toJson(rootJson, writer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getFileSha256(Path path) {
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