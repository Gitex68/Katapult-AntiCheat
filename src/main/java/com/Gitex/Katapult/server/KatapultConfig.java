package com.Gitex.Katapult.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class KatapultConfig {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final File CONFIG_DIR = new File("config/Katapult");
    private static final File CONFIG_FILE = new File(CONFIG_DIR, "katapult_config.json");
    private static final File TEXTURE_WHITELIST_FILE = new File(CONFIG_DIR, "allowed_textures_whitelist.json");
    private static final File TEXTURE_FOLDER = new File(CONFIG_DIR, "client_allow_texture");

    public static boolean ALLOW_CUSTOM_RESOURCE_PACKS = true;
    public static String CONSOLE_LANGUAGE = "en_us"; // Langue  console defaut

    public static final Set<String> ALLOWED_TEXTURE_SHA256 = new HashSet<>();
    private static final Map<String, String> CONSOLE_LANG_MAP = new HashMap<>();

    public static void loadConfig() {
        ALLOWED_TEXTURE_SHA256.clear();

        if (!CONFIG_DIR.exists()) CONFIG_DIR.mkdirs();
        if (!TEXTURE_FOLDER.exists()) TEXTURE_FOLDER.mkdirs();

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

        if (!CONFIG_FILE.exists()) {
            saveConfig();
        } else {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                if (json.has("allow_custom_resource_packs")) {
                    ALLOW_CUSTOM_RESOURCE_PACKS = json.get("allow_custom_resource_packs").getAsBoolean();
                }
                if (json.has("console_language")) {
                    CONSOLE_LANGUAGE = json.get("console_language").getAsString();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        loadConsoleLanguage();

        LOGGER.info("\u001B[32m{}\u001B[0m", getConsoleMsg("katapult.console.textures_init", getTexturePackCount(), ALLOW_CUSTOM_RESOURCE_PACKS));
    }

    private static void loadConsoleLanguage() {
        CONSOLE_LANG_MAP.clear();
        String path = "/assets/katapult/lang/" + CONSOLE_LANGUAGE + ".json";

        try (InputStream is = KatapultConfig.class.getResourceAsStream(path)) {
            if (is != null) {
                JsonObject json = JsonParser.parseReader(new InputStreamReader(is, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String key : json.keySet()) {
                    CONSOLE_LANG_MAP.put(key, json.get(key).getAsString());
                }
            } else {
                LOGGER.warn("[Katapult] Fichier de langue console '{}' introuvable. Les cles brutes s'afficheront.", path);
            }
        } catch (Exception e) {
            LOGGER.error("[Katapult] Erreur lors du chargement de la langue de la console", e);
        }
    }

    public static String getConsoleMsg(String key, Object... args) {
        String text = CONSOLE_LANG_MAP.getOrDefault(key, key);
        try {
            return String.format(text, args);
        } catch (Exception e) {
            return text;
        }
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
        json.addProperty("console_language", CONSOLE_LANGUAGE);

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