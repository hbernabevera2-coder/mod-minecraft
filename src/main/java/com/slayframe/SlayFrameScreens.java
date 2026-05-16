package com.slayframe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Safe menu backgrounds for 1.21.x (avoids double-blur crash with Mod Menu on 1.21.11). */
public final class SlayFrameScreens {

    private SlayFrameScreens() {}

    public static void drawPanelBackground(Screen screen, DrawContext context) {
        int w = screen.width;
        int h = screen.height;
        context.fillGradient(0, 0, w, h, 0xE0101018, 0xF0181828);
        context.fill(0, 0, w, h, 0x60000000);
    }
}
