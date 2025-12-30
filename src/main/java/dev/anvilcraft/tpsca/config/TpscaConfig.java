package dev.anvilcraft.tpsca.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.ChatFormatting;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class TpscaConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get().resolve("tpsca-client.json");
    private static final int MIN_GRAPH_SECONDS = 30;
    private static final int MAX_GRAPH_SECONDS = 60;

    private static TpscaConfig INSTANCE;

    public boolean enabled = true;
    public boolean showPing = true;
    public boolean showLoss = true;
    public boolean showGraph = false;
    public boolean showTooltip = false;
    public boolean showTabPingNumbers = true;

    public int decimals = 1;
    public double smoothing = 0.05D;
    public int graphSeconds = 60;
    public int lossWindowSeconds = 10;

    public double greenThreshold = 19.0D;
    public double yellowThreshold = 15.0D;
    public double redThreshold = 10.0D;
    public double darkRedThreshold = 5.0D;

    public String colorGreen = "green";
    public String colorYellow = "yellow";
    public String colorGold = "gold";
    public String colorRed = "red";
    public String colorDarkRed = "dark_red";

    public static TpscaConfig get() {
        if (INSTANCE == null) {
            INSTANCE = load();
        }
        return INSTANCE;
    }

    public static void reload() {
        INSTANCE = load();
    }

    public static TpscaConfig load() {
        if (!Files.exists(CONFIG_PATH)) {
            TpscaConfig config = new TpscaConfig();
            config.sanitize();
            config.save();
            return config;
        }
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
            TpscaConfig config = GSON.fromJson(reader, TpscaConfig.class);
            if (config == null) {
                config = new TpscaConfig();
            }
            config.sanitize();
            return config;
        } catch (IOException e) {
            TpscaConfig config = new TpscaConfig();
            config.sanitize();
            return config;
        }
    }

    public void save() {
        sanitize();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException ignored) {
        }
    }

    public ChatFormatting colorForGreen() {
        return parseColor(colorGreen, ChatFormatting.GREEN);
    }

    public ChatFormatting colorForYellow() {
        return parseColor(colorYellow, ChatFormatting.YELLOW);
    }

    public ChatFormatting colorForGold() {
        return parseColor(colorGold, ChatFormatting.GOLD);
    }

    public ChatFormatting colorForRed() {
        return parseColor(colorRed, ChatFormatting.RED);
    }

    public ChatFormatting colorForDarkRed() {
        return parseColor(colorDarkRed, ChatFormatting.DARK_RED);
    }

    private void sanitize() {
        decimals = clampInt(decimals, 0, 3);
        smoothing = clampDouble(smoothing, 0.0D, 1.0D);
        graphSeconds = clampInt(graphSeconds, MIN_GRAPH_SECONDS, MAX_GRAPH_SECONDS);
        lossWindowSeconds = clampInt(lossWindowSeconds, 5, 30);

        darkRedThreshold = clampDouble(darkRedThreshold, 0.0D, 20.0D);
        redThreshold = clampDouble(redThreshold, darkRedThreshold + 0.1D, 20.0D);
        yellowThreshold = clampDouble(yellowThreshold, redThreshold + 0.1D, 20.0D);
        greenThreshold = clampDouble(greenThreshold, yellowThreshold + 0.1D, 20.0D);

        colorGreen = normalizeColorName(colorGreen);
        colorYellow = normalizeColorName(colorYellow);
        colorGold = normalizeColorName(colorGold);
        colorRed = normalizeColorName(colorRed);
        colorDarkRed = normalizeColorName(colorDarkRed);

        showGraph = false;
        showTooltip = false;
    }

    private static ChatFormatting parseColor(String name, ChatFormatting fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        ChatFormatting formatting = ChatFormatting.getByName(name.toLowerCase(Locale.ROOT));
        if (formatting == null || !formatting.isColor()) {
            return fallback;
        }
        return formatting;
    }

    private static String normalizeColorName(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        return name.toLowerCase(Locale.ROOT);
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clampDouble(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
