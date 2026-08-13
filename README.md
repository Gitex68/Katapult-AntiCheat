# Katapult - NeoForge AntiCheat System

Katapult is a client/server AntiCheat mod built for Minecraft 1.21 to 1.21.3 (NeoForge). It enforces game integrity by performing cryptographic SHA-256 checksum validations on active client mod files (`.jar`) and resource packs (`.zip`).

This project was built using the `NeoForgeMDKs/MDK-1.21.1-ModDevGradle` template.

---

## Features

- **Cryptographic Mod Verification (SHA-256)**
  - Calculates SHA-256 hashes directly from physical `.jar` files on the client.
  - Automatically generates a server-side whitelist based on installed server mods.
  - Supports optional client-side mods via a dedicated configuration directory.
  - Automatically disconnects clients loading unapproved or modified `.jar` files with clear feedback.

- **Resource Pack Monitoring & Control**
  - Tracks active `.zip` resource packs loaded on the client side.
  - Validates physical SHA-256 hashes to prevent file spoofing or renaming (e.g., hiding X-Ray packs under standard names).
  - Performs real-time checks upon server join and resource reloads (`F3 + T` or menu changes).
  - Offers toggles to allow or restrict custom client resource packs on the fly.

- **Live Server Management & Commands**
  - Hot-reloads configuration files without requiring a server restart.
  - Instantly re-validates all connected players when whitelist settings or policies change.

---

## Configuration & Directory Structure

To configure approved client modifications, simply drag and drop the authorized `.jar` (mods) and `.zip` (resource packs) files into their respective configuration folders. The mod will automatically compute their SHA-256 hashes on reload.

Upon its initial launch, the mod generates the following directory structure inside `config/Katapult/`:

```text
config/
└── Katapult/
    ├── katapult_config.json              # Global mod configuration
    ├── allowed_mods_whitelist.json       # Generated SHA-256 hash list for mods
    ├── allowed_textures_whitelist.json   # Generated SHA-256 hash list for resource packs
    ├── client_optional_mods/             # Drag & drop allowed optional client mods (.jar) here
    └── client_allow_texture/             # Drag & drop allowed resource packs (.zip) here
```

---

## Available Commands

Katapult provides operator commands to manage the security system dynamically (requires permission level 4):

`/reloadwhitelist`

  - Reloads all mod/texture whitelists and configuration files on the fly.

`/allowcustompacks <true/false>`

  - Instantly allows (`true`) or blocks (`false`) custom resource packs across the server and re-checks all online players immediately.

---

## Roadmap

Upcoming features and planned updates for __Katapult__:

- **Multi-Modloader Compatibility**: Expanding support to include Fabric, Forge, and Quilt.
- **Extended Minecraft Versions**: Porting Katapult across multiple older and newer Minecraft versions.
- **Language**: More languages compatibility.

---

## 📥 Download

Get the latest compiled JAR file directly from the release link:

* **Direct Download:** [katapult-1.2.4.jar](https://github.com/Gitex68/Katapult-AntiCheat/releases/download/mod/katapult-1.2.4.jar)

> **Note:** For all previous versions and full release notes, check the [Releases](https://github.com/Gitex68/Katapult-AntiCheat/releases) page.
