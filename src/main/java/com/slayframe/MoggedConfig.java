package com.slayframe;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class MoggedConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("slayframe");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("config.json");
    private static final Path DEFAULT_FACE = CONFIG_DIR.resolve("face.png");

    public String faceFile = "face.png";
    public String gapFile = "gap.png";
    public int overlaySeconds = 5;
    public float auraVolume = 1.0f;
    public boolean overlayEnabled = true;
    public boolean auraSound = true;
    public boolean grayFace = true;
    public boolean customGapEnabled = false;

    public String overlayText = "SLAYED";
    public String textColorHex = "FF2222";
    public String textGlowHex = "FF283C";
    public boolean textBold = true;
    public boolean textItalic = false;
    public boolean showOverlayText = true;
    public float textScale = 1.0f;
    /** 0 = left edge, 0.5 = center, 1 = right edge (screen). */
    public float textPosX = 0.5f;
    /** 0 = top, 1 = bottom (screen). */
    public float textPosY = 0.72f;

    private static MoggedConfig instance;

    public static MoggedConfig get() {
        if (instance == null) {
            load();
        }
        if (instance == null) {
            instance = new MoggedConfig();
        }
        return instance;
    }

    public static void load() {
        try {
            Files.createDirectories(CONFIG_DIR);
            if (!Files.exists(CONFIG_FILE)) {
                instance = new MoggedConfig();
                save();
                copyDefaultFaceIfMissing();
                return;
            }
            try (Reader r = Files.newBufferedReader(CONFIG_FILE)) {
                instance = GSON.fromJson(r, MoggedConfig.class);
            }
            if (instance == null) {
                instance = new MoggedConfig();
            }
            instance.normalize();
            copyDefaultFaceIfMissing();
        } catch (IOException e) {
            instance = new MoggedConfig();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_DIR);
            try (Writer w = Files.newBufferedWriter(CONFIG_FILE)) {
                GSON.toJson(instance, w);
            }
        } catch (IOException ignored) {
        }
    }

    public Path facePath() {
        return CONFIG_DIR.resolve(faceFile);
    }

    public Path gapPath() {
        return CONFIG_DIR.resolve(gapFile);
    }

    public static Path configDir() {
        return CONFIG_DIR;
    }

    public void normalize() {
        overlayText = OverlayTextStyle.sanitize(overlayText);
        textColorHex = normalizeHex(textColorHex, "FF2222");
        textGlowHex = normalizeHex(textGlowHex, "FF283C");
        textScale = Math.max(0.5f, Math.min(2.0f, textScale));
        textPosX = Math.max(0.05f, Math.min(0.95f, textPosX));
        textPosY = Math.max(0.08f, Math.min(0.92f, textPosY));
        overlaySeconds = Math.max(2, Math.min(15, overlaySeconds));
    }

    private static String normalizeHex(String hex, String fallback) {
        int parsed = OverlayTextStyle.parseColor(hex, (int) Long.parseLong(fallback, 16));
        return String.format("%06X", parsed & 0xFFFFFF);
    }

    private static void copyDefaultFaceIfMissing() throws IOException {
        if (Files.exists(DEFAULT_FACE)) {
            return;
        }
        try (var stream = SlayFrameClient.class.getResourceAsStream(
                "/assets/slayframe/textures/gui/face.png")) {
            if (stream != null) {
                Files.copy(stream, DEFAULT_FACE);
                return;
            }
        }
        try {
            ImageUtil.writeDefaultFacePng(DEFAULT_FACE);
        } catch (Exception ignored) {
        }
    }
}
