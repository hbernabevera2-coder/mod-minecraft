package com.slayframe;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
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
}
