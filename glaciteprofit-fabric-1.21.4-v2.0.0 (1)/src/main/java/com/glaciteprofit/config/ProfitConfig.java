package com.glaciteprofit.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.glaciteprofit.GlaciteProfitClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class ProfitConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public String priceMode = "instant_sell";
    public int bazaarRefreshSeconds = 60;
    public boolean trackMinedDrops = true;
    public boolean trackMobDrops = true;
    public boolean trackAutomatonDrops = true;
    public boolean trackGlaciteTunnels = true;
    public boolean trackMineshafts = true;
    public boolean useSackMessages = true;
    public boolean useInventoryDelta = true;
    public boolean showTooltipValues = true;
    public boolean autoPauseOnLobbyLeave = true;
    public int quickForgePercent = 30;

    // Only the Tracker can be pinned to the player HUD
    public boolean showOnHud = true;
    public boolean compactMode = false;
    public boolean showCoinsPerHour = true;
    public boolean showMinedMobSplit = true;
    public boolean showTimer = true;
    public boolean showBazaarAge = true;
    public boolean showTopDrops = true;
    public int maxTopDrops = 5;
    public float xPercent = 3f;
    public float yPercent = 6f;
    public float scale = 1f;
    public int opacity = 84;

    public static Path getModConfigDir() {
        return FabricLoader.getInstance().getConfigDir().resolve(GlaciteProfitClient.MOD_ID);
    }

    public static Path getConfigFile() {
        return getModConfigDir().resolve("config.json");
    }

    public static ProfitConfig load() {
        Path file = getConfigFile();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                ProfitConfig loaded = GSON.fromJson(reader, ProfitConfig.class);
                if (loaded != null) return loaded;
            } catch (IOException ex) {
                GlaciteProfitClient.LOGGER.warn("Failed to read config.json, using defaults", ex);
            }
        }
        ProfitConfig defaults = new ProfitConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        try {
            Files.createDirectories(getModConfigDir());
            try (Writer writer = Files.newBufferedWriter(getConfigFile())) {
                GSON.toJson(this, writer);
            }
        } catch (IOException ex) {
            GlaciteProfitClient.LOGGER.warn("Failed to save config.json", ex);
        }
    }
}
