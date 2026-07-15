package net.hbcrawl.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.hbcrawl.HalfBlockCrawl;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Gson-backed JSON config for HalfBlockCrawl.
 * All fields are authoritative defaults; the file is created if absent.
 */
public class HalfBlockCrawlConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_FILE = "halfblockcrawl.json";

    /** Server-side crawl speed multiplier — clamped server-side to (0, 1]. */
    public double crawlSpeedMultiplier = 0.6;

    /**
     * If true, the player receives an action-bar message when
     * standing is denied (blocked by ceiling).
     */
    public boolean actionBarMessages = true;

    /**
     * Kill-switch: if true, the pose mixin (PlayerEntityPoseMixin) is
     * bypassed entirely at runtime. Use when a mixin conflict is detected
     * with another mod. Requires restart to take effect.
     */
    public boolean compatibilityMode = false;

    // --- Singleton ---
    private static HalfBlockCrawlConfig INSTANCE;

    private HalfBlockCrawlConfig() {}

    public static HalfBlockCrawlConfig get() {
        if (INSTANCE == null) {
            INSTANCE = load();
        }
        return INSTANCE;
    }

    /** Clamps crawlSpeedMultiplier server-side to (0, 1] so a malicious client value can't help. */
    public double getValidatedSpeedMultiplier() {
        return Math.max(0.01, Math.min(1.0, crawlSpeedMultiplier));
    }

    // --- Load / Save ---

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
    }

    public static HalfBlockCrawlConfig load() {
        Path path = configPath();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                HalfBlockCrawlConfig cfg = GSON.fromJson(reader, HalfBlockCrawlConfig.class);
                if (cfg != null) {
                    save(cfg); // re-save to fill in any new fields with defaults
                    return cfg;
                }
            } catch (IOException e) {
                HalfBlockCrawl.LOGGER.error("Failed to read config, using defaults", e);
            }
        }
        HalfBlockCrawlConfig defaults = new HalfBlockCrawlConfig();
        save(defaults);
        return defaults;
    }

    public static void save(HalfBlockCrawlConfig cfg) {
        try (Writer writer = Files.newBufferedWriter(configPath())) {
            GSON.toJson(cfg, writer);
        } catch (IOException e) {
            HalfBlockCrawl.LOGGER.error("Failed to save config", e);
        }
    }
}
