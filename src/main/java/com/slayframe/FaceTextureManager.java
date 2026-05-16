package com.slayframe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FaceTextureManager {

    private static final Logger LOG = LoggerFactory.getLogger("slayframe");
    public static final Identifier FACE_ID = Identifier.of("slayframe", "dynamic/face");
    public static final Identifier GAP_PREVIEW_ID = Identifier.of("slayframe", "dynamic/gap_preview");
    private static final int MAX_SIZE = 512;

    private static NativeImageBackedTexture texture;
    private static boolean ready;
    private static int texWidth;
    private static int texHeight;
    private static String lastFaceError = "";

    private static NativeImageBackedTexture gapTexture;
    private static boolean gapReady;
    private static int gapTexWidth;
    private static int gapTexHeight;
    private static String lastGapError = "";

    private FaceTextureManager() {}

    public static boolean isReady() {
        return ready;
    }

    public static String getLastFaceError() {
        return lastFaceError;
    }

    public static String getLastGapError() {
        return lastGapError;
    }

    public static int getTexWidth() {
        return texWidth;
    }

    public static int getTexHeight() {
        return texHeight;
    }

    public static boolean isGapReady() {
        return gapReady;
    }

    public static int getGapTexWidth() {
        return gapTexWidth;
    }

    public static int getGapTexHeight() {
        return gapTexHeight;
    }

    public static void scheduleReload() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.execute(FaceTextureManager::reloadSafe);
        }
    }

    public static void scheduleGapReload() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.execute(FaceTextureManager::reloadGapSafe);
        }
    }

    public static void ensureLoaded() {
        if (!ready) {
            reloadSafe();
        }
    }

    public static void ensureGapLoaded() {
        Path gap = MoggedConfig.get().gapPath();
        if (Files.isRegularFile(gap) && !gapReady) {
            reloadGapSafe();
        }
    }

    public static void reloadSafe() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) {
            return;
        }

        try {
            NativeImage image = loadFaceImage();
            image = ImageUtil.downscaleNative(image, MAX_SIZE);

            if (MoggedConfig.get().grayFace) {
                applyGrayscale(image);
            }

            bindImage(client, FACE_ID, image, true);
            lastFaceError = "";
            LOG.info("SlayFrame face texture OK ({}x{})", texWidth, texHeight);
        } catch (Throwable t) {
            ready = false;
            texWidth = 0;
            texHeight = 0;
            lastFaceError = describeError(t);
            LOG.error("Failed to load face texture: {}", lastFaceError, t);
        }
    }

    public static void reloadGapSafe() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) {
            return;
        }

        try {
            Path path = MoggedConfig.get().gapPath();
            if (!Files.isRegularFile(path)) {
                clearGap(client);
                lastGapError = "";
                return;
            }

            NativeImage image = ImageUtil.loadGapNativeImage(path, MAX_SIZE);
            bindImage(client, GAP_PREVIEW_ID, image, false);
            lastGapError = "";
        } catch (Throwable t) {
            gapReady = false;
            gapTexWidth = 0;
            gapTexHeight = 0;
            lastGapError = describeError(t);
            LOG.error("Failed to load gap preview texture", t);
        }
    }

    private static void bindImage(MinecraftClient client, Identifier id, NativeImage image, boolean face) {
        int w = image.getWidth();
        int h = image.getHeight();
        if (w <= 0 || h <= 0) {
            image.close();
            throw new IllegalStateException("Image has invalid size " + w + "x" + h);
        }

        NativeImageBackedTexture old = face ? texture : gapTexture;
        if (old != null) {
            client.getTextureManager().destroyTexture(id);
            old.close();
        }

        NativeImageBackedTexture target = new NativeImageBackedTexture(() -> id.toString(), image);
        client.getTextureManager().registerTexture(id, target);
        target.upload();

        if (face) {
            texture = target;
            texWidth = w;
            texHeight = h;
            ready = true;
        } else {
            gapTexture = target;
            gapTexWidth = w;
            gapTexHeight = h;
            gapReady = true;
        }
    }

    private static void clearGap(MinecraftClient client) {
        if (gapTexture != null) {
            client.getTextureManager().destroyTexture(GAP_PREVIEW_ID);
            gapTexture.close();
            gapTexture = null;
        }
        gapReady = false;
        gapTexWidth = 0;
        gapTexHeight = 0;
    }

    private static NativeImage loadFaceImage() throws Exception {
        Path path = MoggedConfig.get().facePath();
        if (!Files.isRegularFile(path)) {
            Files.createDirectories(path.getParent());
            ImageUtil.writeDefaultFacePng(path);
        }
        if (Files.isRegularFile(path)) {
            try {
                return ImageUtil.loadFaceNativeImage(path, MAX_SIZE);
            } catch (Exception e) {
                LOG.warn("AWT load failed for {}, trying NativeImage.read", path, e);
                try (InputStream in = Files.newInputStream(path)) {
                    return NativeImage.read(in);
                }
            }
        }
        return ImageUtil.createDefaultFace(128);
    }

    private static void applyGrayscale(NativeImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getColorArgb(x, y);
                int a = (argb >> 24) & 0xFF;
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                int gray = (int) (r * 0.30 + g * 0.59 + b * 0.11);
                image.setColorArgb(x, y, (a << 24) | (gray << 16) | (gray << 8) | gray);
            }
        }
    }

    private static String describeError(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String msg = root.getMessage();
        if (msg == null || msg.isBlank()) {
            return root.getClass().getSimpleName();
        }
        if (msg.length() > 48) {
            msg = msg.substring(0, 45) + "...";
        }
        return msg;
    }
}
