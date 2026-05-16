package com.slayframe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.file.Files;

public final class FaceTextureManager {

    private static final Logger LOG = LoggerFactory.getLogger("slayframe");
    public static final Identifier FACE_ID = Identifier.of("slayframe", "dynamic/face");
    private static final int MAX_SIZE = 512;

    private static NativeImageBackedTexture texture;
    private static boolean ready;
    private static int texWidth;
    private static int texHeight;

    private FaceTextureManager() {}

    public static boolean isReady() {
        return ready;
    }

    public static int getTexWidth() {
        return texWidth;
    }

    public static int getTexHeight() {
        return texHeight;
    }

    public static void scheduleReload() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.execute(FaceTextureManager::reloadSafe);
        }
    }

    public static void reloadSafe() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) {
            return;
        }

        try {
            NativeImage image = loadImage();
            if (image == null) {
                ready = false;
                return;
            }

            image = downscale(image, MAX_SIZE);

            if (MoggedConfig.get().grayFace) {
                applyGrayscale(image);
            }

            if (texture != null) {
                client.getTextureManager().destroyTexture(FACE_ID);
                texture.close();
                texture = null;
            }

            texWidth = image.getWidth();
            texHeight = image.getHeight();
            texture = new NativeImageBackedTexture(image);
            client.getTextureManager().registerTexture(FACE_ID, texture);
            ready = true;
        } catch (Throwable t) {
            ready = false;
            texWidth = 0;
            texHeight = 0;
            LOG.error("Failed to load face texture", t);
        }
    }

    private static NativeImage downscale(NativeImage image, int max) {
        int w = image.getWidth();
        int h = image.getHeight();
        if (w <= max && h <= max) {
            return image;
        }
        float scale = Math.min(max / (float) w, max / (float) h);
        int nw = Math.max(1, (int) (w * scale));
        int nh = Math.max(1, (int) (h * scale));
        NativeImage out = new NativeImage(nw, nh, false);
        for (int y = 0; y < nh; y++) {
            int sy = y * h / nh;
            for (int x = 0; x < nw; x++) {
                int sx = x * w / nw;
                out.setColorArgb(x, y, image.getColorArgb(sx, sy));
            }
        }
        image.close();
        return out;
    }

    private static NativeImage loadImage() {
        try {
            if (Files.exists(MoggedConfig.get().facePath())) {
                try (InputStream in = Files.newInputStream(MoggedConfig.get().facePath())) {
                    return NativeImage.read(in);
                }
            }
        } catch (Exception ignored) {
        }

        try (InputStream in = SlayFrameClient.class.getResourceAsStream(
                "/assets/slayframe/textures/gui/face.png")) {
            if (in != null) {
                return NativeImage.read(in);
            }
        } catch (Exception ignored) {
        }
        return null;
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
}
