package com.slayframe;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/**
 * Draws dynamically registered textures (e.g. face PNG).
 * Use {@link DrawContext#drawTexture}, not {@code drawGuiTexture} — the latter only
 * resolves sprites from the GUI atlas and will not show custom texture IDs.
 */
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
            ctx.drawTexture(
                    RenderPipelines.GUI_TEXTURED,
                    texture,
                    x,
                    y,
                    u,
                    v,
                    width,
                    height,
                    textureWidth,
                    textureHeight,
                    color
            );
        } else {
            ctx.drawTexture(
                    RenderPipelines.GUI_TEXTURED,
                    texture,
                    x,
                    y,
                    u,
                    v,
                    width,
                    height,
                    width,
                    height,
                    textureWidth,
                    textureHeight,
                    color
            );
        }
    }
}
