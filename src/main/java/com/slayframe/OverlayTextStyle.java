package com.slayframe;

import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class OverlayTextStyle {

    private OverlayTextStyle() {}

    public static String sanitize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "SLAYED";
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 32) {
            trimmed = trimmed.substring(0, 32);
        }
        return trimmed;
    }

    public static int parseColor(String hex, int fallback) {
        if (hex == null || hex.isBlank()) {
            return fallback;
        }
        String value = hex.trim().replace("#", "");
        try {
            if (value.length() == 6) {
                return 0xFF000000 | Integer.parseInt(value, 16);
            }
            if (value.length() == 8) {
                return (int) Long.parseLong(value, 16);
            }
        } catch (NumberFormatException ignored) {
        }
        return fallback;
    }

    public static Text styledLabel(MoggedConfig config) {
        String label = sanitize(config.overlayText);
        int rgb = parseColor(config.textColorHex, 0xFFFF2222) & 0x00FFFFFF;
        Style style = Style.EMPTY.withColor(rgb);
        if (config.textBold) {
            style = style.withBold(true);
        }
        if (config.textItalic) {
            style = style.withItalic(true);
        }
        return Text.literal(label).setStyle(style);
    }

    public static int glowRgb(MoggedConfig config) {
        return parseColor(config.textGlowHex, 0xFFFF283C) & 0x00FFFFFF;
    }

    public static Formatting[] presetNames() {
        return new Formatting[] {
                Formatting.RED,
                Formatting.GOLD,
                Formatting.GREEN,
                Formatting.AQUA,
                Formatting.LIGHT_PURPLE,
                Formatting.WHITE
        };
    }

    public static String hexFromFormatting(Formatting formatting) {
        Integer color = formatting.getColorValue();
        if (color == null) {
            return "FFFFFF";
        }
        return String.format("%06X", color & 0xFFFFFF);
    }
}
