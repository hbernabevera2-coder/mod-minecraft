package com.slayframe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Menu previews for in-game face overlay and round gap icon. */
public final class PreviewDraw {

    private PreviewDraw() {}

    public static void drawFaceSlot(
            DrawContext ctx,
            TextRenderer textRenderer,
            int centerX,
            int baseY,
            int maxSize,
            String fileName,
            boolean enabled,
            Identifier textureId,
            boolean textureReady,
            int texW,
            int texH
    ) {
        drawSlotHeader(ctx, textRenderer, centerX, baseY, "§eKill overlay", "§7On player kill", fileName, enabled);

        int py = baseY + 22;
        int cx = centerX;
        int box = maxSize;

        ctx.fill(cx - box / 2 - 3, py - 3, cx + box / 2 + 3, py + box + 3, 0xFF252535);
        ctx.fill(cx - box / 2 - 2, py - 2, cx + box / 2 + 2, py + box + 2, 0xFF101018);

        if (enabled && textureReady && texW > 0 && texH > 0) {
            float fit = Math.min(box / (float) texW, box / (float) texH);
            int drawW = Math.max(1, (int) (texW * fit));
            int drawH = Math.max(1, (int) (texH * fit));
            int px = cx - drawW / 2;
            GuiTextures.draw(ctx, textureId, px, py, 0f, 0f, drawW, drawH, texW, texH, 0xFFFFFFFF);
        } else {
            String hint = enabled ? "§8Loading…" : "§8OFF";
            if (enabled && textureId.equals(FaceTextureManager.FACE_ID)) {
                String err = FaceTextureManager.getLastFaceError();
                if (!err.isEmpty()) {
                    hint = "§c" + (err.length() > 22 ? err.substring(0, 22) + "…" : err);
                }
            }
            drawPlaceholder(ctx, textRenderer, cx, py + box / 2 - 4, box, hint);
        }
    }

    public static void drawGapSlot(
            DrawContext ctx,
            TextRenderer textRenderer,
            int centerX,
            int baseY,
            int diameter,
            String fileName,
            boolean enabled,
            Identifier textureId,
            boolean textureReady,
            int texW,
            int texH
    ) {
        drawSlotHeader(ctx, textRenderer, centerX, baseY, "§6Golden apple", "§7Round · in hand", fileName, enabled);

        int cy = baseY + 22 + diameter / 2;
        int cx = centerX;
        int r = diameter / 2;

        drawCircleFrame(ctx, cx, cy, r + 3, 0xFF252535);
        drawCircleFrame(ctx, cx, cy, r + 2, 0xFF101018);

        if (textureReady && texW > 0 && texH > 0) {
            int draw = diameter;
            int px = cx - draw / 2;
            int py = cy - draw / 2;
            int tint = enabled ? 0xFFFFFFFF : 0x88FFFFFF;
            GuiTextures.draw(ctx, textureId, px, py, 0f, 0f, draw, draw, texW, texH, tint);
            int ring = enabled ? 0x55FFD700 : 0x44AAAAAA;
            drawCircleFrame(ctx, cx, cy, r + 1, ring);
        } else {
            drawPlaceholder(ctx, textRenderer, cx, cy - 4, diameter, "§8…");
        }
    }

    private static void drawSlotHeader(
            DrawContext ctx,
            TextRenderer textRenderer,
            int cx,
            int y,
            String title,
            String subtitle,
            String fileName,
            boolean enabled
    ) {
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(title), cx, y, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(subtitle), cx, y + 10, 0xFFAAAAAA);
        String name = enabled ? "§f" + fileName : "§8" + fileName + " §7(disabled)";
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(name), cx, y + 20, 0xFFDDDDDD);
    }

    private static void drawPlaceholder(DrawContext ctx, TextRenderer textRenderer, int cx, int cy, int size, String text) {
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(text), cx, cy, 0xFF666666);
    }

    private static void drawCircleFrame(DrawContext ctx, int cx, int cy, int radius, int color) {
        int segments = 32;
        for (int i = 0; i < segments; i++) {
            double a0 = (i / (double) segments) * Math.PI * 2;
            double a1 = ((i + 1) / (double) segments) * Math.PI * 2;
            int x0 = cx + (int) (Math.cos(a0) * radius);
            int y0 = cy + (int) (Math.sin(a0) * radius);
            int x1 = cx + (int) (Math.cos(a1) * radius);
            int y1 = cy + (int) (Math.sin(a1) * radius);
            drawThickLine(ctx, x0, y0, x1, y1, color);
        }
    }

    private static void drawThickLine(DrawContext ctx, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int steps = Math.max(dx, dy);
        if (steps == 0) {
            ctx.fill(x0, y0, x0 + 1, y0 + 1, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = x0 + (x1 - x0) * i / steps;
            int y = y0 + (y1 - y0) * i / steps;
            ctx.fill(x, y, x + 1, y + 1, color);
        }
    }
}
