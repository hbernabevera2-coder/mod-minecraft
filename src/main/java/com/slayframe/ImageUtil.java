package com.slayframe;

import net.minecraft.client.texture.NativeImage;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ImageUtil {

    private ImageUtil() {}

    public static BufferedImage readImage(Path path) throws Exception {
        try (InputStream in = Files.newInputStream(path)) {
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                throw new IllegalArgumentException("Unsupported or corrupt image file");
            }
            return image;
        }
    }

    /** High-quality square resize (multi-step downscale for sharp item textures). */
    public static BufferedImage resizeSquareHQ(BufferedImage source, int size) {
        BufferedImage square = cropCenterSquare(source);
        int w = square.getWidth();
        int h = square.getHeight();
        BufferedImage current = square;

        while (w > size * 2 || h > size * 2) {
            w = Math.max(size, w / 2);
            h = Math.max(size, h / 2);
            current = scale(current, w, h);
        }

        if (w != size || h != size) {
            current = scale(current, size, size);
        }
        if (current != square) {
            square.flush();
        }
        return current;
    }

    public static BufferedImage resizeSquare(BufferedImage image, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, size, size, null);
        g.dispose();
        return out;
    }

    private static BufferedImage cropCenterSquare(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        if (w == h) {
            return image;
        }
        int side = Math.min(w, h);
        int x = (w - side) / 2;
        int y = (h - side) / 2;
        return image.getSubimage(x, y, side, side);
    }

    private static BufferedImage scale(BufferedImage source, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(source, 0, 0, w, h, null);
        g.dispose();
        if (source != out) {
            source.flush();
        }
        return out;
    }

    public static void writePng(BufferedImage image, Path target) throws Exception {
        Files.createDirectories(target.getParent());
        if (!ImageIO.write(image, "png", target.toFile())) {
            throw new IllegalStateException("Could not write PNG");
        }
    }

    /** Round icon for golden apple in hand / HUD (transparent outside the circle). */
    public static BufferedImage applyCircularMask(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setClip(new Ellipse2D.Float(0, 0, w, h));
        g.drawImage(source, 0, 0, null);
        g.dispose();
        if (source != out) {
            source.flush();
        }
        return out;
    }

    public static NativeImage toNativeImage(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        NativeImage nativeImage = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = image.getRGB(x, y);
                nativeImage.setColorArgb(x, y, (argb & 0xFF000000) != 0 ? argb : argb | 0xFF000000);
            }
        }
        return nativeImage;
    }

    public static NativeImage loadGapNativeImage(Path path, int maxSize) throws Exception {
        BufferedImage image = readImage(path);
        image = resizeSquareHQ(image, maxSize);
        image = applyCircularMask(image);
        return toNativeImage(image);
    }

    public static NativeImage loadFaceNativeImage(Path path, int maxSize) throws Exception {
        try {
            BufferedImage image = readImage(path);
            image = resizeSquareHQ(image, maxSize);
            return toNativeImage(image);
        } catch (Exception awt) {
            try (InputStream in = Files.newInputStream(path)) {
                NativeImage nativeImage = NativeImage.read(in);
                return downscaleNative(nativeImage, maxSize);
            } catch (Exception mc) {
                mc.addSuppressed(awt);
                throw mc;
            }
        }
    }

    public static NativeImage downscaleNative(NativeImage image, int max) {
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

    /** Built-in placeholder when no face file exists yet. */
    public static NativeImage createDefaultFace(int size) {
        NativeImage img = new NativeImage(size, size, false);
        int cx = size / 2;
        int cy = size / 2;
        int r = size / 2 - 2;
        int r2 = r * r;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int dx = x - cx;
                int dy = y - cy;
                if (dx * dx + dy * dy <= r2) {
                    int t = (x + y) * 255 / (size * 2);
                    int rC = Math.min(255, 120 + t);
                    int gC = Math.min(255, 60 + t / 2);
                    int bC = Math.min(255, 80 + t / 3);
                    img.setColorArgb(x, y, 0xFF000000 | (rC << 16) | (gC << 8) | bC);
                } else {
                    img.setColorArgb(x, y, 0);
                }
            }
        }
        return img;
    }

    public static void writeDefaultFacePng(Path target) throws Exception {
        NativeImage img = createDefaultFace(128);
        BufferedImage buf = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                buf.setRGB(x, y, img.getColorArgb(x, y));
            }
        }
        img.close();
        writePng(buf, target);
        buf.flush();
    }
}
