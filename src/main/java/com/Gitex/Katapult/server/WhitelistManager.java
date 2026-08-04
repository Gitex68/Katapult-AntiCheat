package com.Gitex.Katapult.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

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
    private static final File MOD_WHITELIST_FILE = new File(CONFIG_DIR, "allowed_mods_whitelist.json");
    private static final File OPTIONAL_MODS_FOLDER = new File(CONFIG_DIR, "client_optional_mods");
    private static final File SERVER_MODS_FOLDER = new File("mods");

    public static final Set<String> ALLOWED_SHA256 = new HashSet<>();

    public static void generateAndLoadWhitelist() {
        ALLOWED_SHA256.clear();

        if (!CONFIG_DIR.exists()) CONFIG_DIR.mkdirs();
        if (!OPTIONAL_MODS_FOLDER.exists()) OPTIONAL_MODS_FOLDER.mkdirs();

        JsonArray modsArray = new JsonArray();

        scanFolder(SERVER_MODS_FOLDER, "Server Mod", modsArray);

        scanFolder(OPTIONAL_MODS_FOLDER, "Optional Client Mod", modsArray);

        JsonObject rootJson = new JsonObject();
        rootJson.add("allowed_mods", modsArray);

        try (FileWriter writer = new FileWriter(MOD_WHITELIST_FILE)) {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            gson.toJson(rootJson, writer);
        } catch (Exception e) {
            e.printStackTrace();
        }

        System.out.println("\u001B[32m[Katapult] Whitelist Mods chargée : " + ALLOWED_SHA256.size() + " empreinte(s) SHA-256 autorisée(s).\u001B[0m");
    }

    private static void scanFolder(File folder, String type, JsonArray jsonArray) {
        if (!folder.exists()) return;

        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".jar"));
        if (files == null) return;

        for (File file : files) {
            String sha256 = getFileSha256(file.toPath());
            if (!sha256.equals("UNKNOWN")) {
                ALLOWED_SHA256.add(sha256.toLowerCase());

                JsonObject modObj = new JsonObject();
                modObj.addProperty("file", file.getName());
                modObj.addProperty("type", type);
                modObj.addProperty("sha256", sha256);
                jsonArray.add(modObj);
            }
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