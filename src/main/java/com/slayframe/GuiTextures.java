package com.slayframe;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** GUI drawing for Minecraft 1.21.11 only. */
public final class GuiTextures {

    private GuiTextures() {}

    public static void draw(
            DrawContext ctx,
            Identifier texture,
            int x,
            int y,
            float u,
            float v,
            int width,
            int height,
            int textureWidth,
            int textureHeight,
            int color
    ) {
        if (width == textureWidth && height == textureHeight) {
            ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, texture, x, y, width, height, color);
        } else {
            ctx.drawGuiTexture(
                    RenderPipelines.GUI_TEXTURED,
                    texture,
                    textureWidth,
                    textureHeight,
                    (int) u,
                    (int) v,
                    x,
                    y,
                    width,
                    height,
                    color
            );
        }
    }
}
