package com.slayframe;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Solo si TÚ matas a otro jugador. Overlay estético + aura. */
public final class KillOverlayManager {

    private static final Logger LOG = LoggerFactory.getLogger("slayframe");
    private static final Identifier HUD_LAYER_ID = Identifier.of("slayframe", "kill_overlay");
    private static final int FADE_TICKS = 18;
    private static final int INTRO_TICKS = 14;

    private static PlayerEntity tracked;
    private static long lastAttackMs;
    private static int showTicks;
    private static int overlayTicksMax;
    private static boolean initialized;

    private KillOverlayManager() {}

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (player != client.player || !player.isAlive()) {
                return ActionResult.PASS;
            }
            if (entity instanceof PlayerEntity target
                    && target != client.player
                    && target.isAlive()
                    && !target.isSpectator()) {
                tracked = target;
                lastAttackMs = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                reset();
                return;
            }

            if (!client.player.isAlive()) {
                reset();
                tracked = null;
                return;
            }

            if (showTicks > 0) {
                showTicks--;
            }

            if (tracked == null) {
                return;
            }

            if (tracked == client.player || System.currentTimeMillis() - lastAttackMs > 8000L) {
                tracked = null;
                return;
            }

            if (!tracked.isAlive() || tracked.isRemoved()) {
                if (didLocalPlayerKill(client, tracked)) {
                    triggerKillFx(client);
                }
                tracked = null;
            }
        });

        registerHudLayer();
    }

    private static void registerHudLayer() {
        try {
            HudElementRegistry.attachElementAfter(
                    VanillaHudElements.MISC_OVERLAYS,
                    HUD_LAYER_ID,
                    KillOverlayManager::renderHud
            );
            LOG.info("SlayFrame HUD registered (HudElementRegistry)");
        } catch (Throwable t) {
            HudRenderCallback.EVENT.register(KillOverlayManager::renderHudLegacy);
            LOG.info("SlayFrame HUD registered (HudRenderCallback fallback)");
        }
    }

    private static void renderHudLegacy(DrawContext ctx, RenderTickCounter tickCounter) {
        renderHud(ctx, tickCounter);
    }

    private static boolean didLocalPlayerKill(MinecraftClient client, PlayerEntity victim) {
        DamageSource source = victim.getRecentDamageSource();
        if (source != null && source.getAttacker() == client.player) {
            return true;
        }
        return victim.getAttacker() == client.player;
    }

    private static void triggerKillFx(MinecraftClient client) {
        if (!MoggedConfig.get().overlayEnabled) {
            return;
        }
        overlayTicksMax = MoggedConfig.get().overlaySeconds * 20;
        showTicks = overlayTicksMax;
        FaceTextureManager.ensureLoaded();

        if (MoggedConfig.get().auraSound) {
            float vol = MathHelper.clamp(MoggedConfig.get().auraVolume, 0.1f, 2.0f);
            client.getSoundManager().play(
                    new PositionedSoundInstance(
                            ModSounds.AURA,
                            SoundCategory.PLAYERS,
                            vol,
                            1.0f,
                            net.minecraft.client.sound.SoundInstance.createRandom(),
                            client.player.getX(),
                            client.player.getY(),
                            client.player.getZ()
                    )
            );
        }
    }

    private static void reset() {
        showTicks = 0;
        tracked = null;
    }

    private static void renderHud(DrawContext ctx, RenderTickCounter tickCounter) {
        renderHudContent(ctx);
    }

    private static void renderHudContent(DrawContext ctx) {
        if (!MoggedConfig.get().overlayEnabled || showTicks <= 0 || overlayTicksMax <= 0) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.isAlive()) {
            return;
        }

        FaceTextureManager.ensureLoaded();

        boolean faceReady = FaceTextureManager.isReady();
        int texW = FaceTextureManager.getTexWidth();
        int texH = FaceTextureManager.getTexHeight();

        float alpha = fadeAlpha(showTicks, overlayTicksMax);
        float intro = easeOutCubic(entryProgress(showTicks, overlayTicksMax));
        float life = 1f - showTicks / (float) overlayTicksMax;
        float pulse = 1.0f + 0.025f * MathHelper.sin(life * 28f);
        float scale = (0.88f + 0.12f * intro) * pulse;

        int sw = client.getWindow().getScaledWidth();
        int sh = client.getWindow().getScaledHeight();
        renderBackdrop(ctx, sw, sh, alpha);

        int drawW = 0;
        int drawH = 0;
        int faceX = sw / 2;
        int faceY = sh / 2;
        int cx;
        int cy;

        if (faceReady && texW > 0 && texH > 0) {
            int maxBox = (int) (Math.min(sw, sh) * 0.39f * scale);
            float fit = Math.min(maxBox / (float) texW, maxBox / (float) texH);
            drawW = Math.max(1, (int) (texW * fit));
            drawH = Math.max(1, (int) (texH * fit));

            int pad = 16;
            int cardW = drawW + pad * 2;
            int cardH = drawH + pad * 2;
            cx = (sw - cardW) / 2;
            cy = (sh - cardH) / 2 + (int) ((1f - intro) * 18f);
            faceX = (sw - drawW) / 2;
            faceY = cy + pad;

            float glowPulse = 0.65f + 0.35f * MathHelper.sin(life * 40f);
            renderCard(ctx, cx, cy, cardW, cardH, alpha, glowPulse);

            int tint = 0xFFFFFF | ((int) (alpha * 255) << 24);
            GuiTextures.draw(
                    ctx,
                    FaceTextureManager.FACE_ID,
                    faceX,
                    faceY,
                    0.0f,
                    0.0f,
                    drawW,
                    drawH,
                    texW,
                    texH,
                    tint
            );
            renderImageVignette(ctx, faceX, faceY, drawW, drawH, alpha);
        } else {
            int cardW = (int) (Math.min(sw, sh) * 0.35f);
            int cardH = cardW;
            cx = (sw - cardW) / 2;
            cy = (sh - cardH) / 2 + (int) ((1f - intro) * 18f);
            renderCard(ctx, cx, cy, cardW, cardH, alpha, 1f);
            String err = FaceTextureManager.getLastFaceError();
            ctx.drawCenteredTextWithShadow(
                    client.textRenderer,
                    Text.literal(err.isEmpty() ? "§8Loading face..." : "§c" + err),
                    sw / 2,
                    sh / 2 - 4,
                    0xFFAAAAAA
            );
        }

        if (MoggedConfig.get().showOverlayText) {
            renderMoggedLabel(ctx, client, sw, sh, alpha, intro);
        }
    }

    private static void renderBackdrop(DrawContext ctx, int sw, int sh, float alpha) {
        int top = argb(alpha * 0.55f, 4, 2, 10);
        int mid = argb(alpha * 0.25f, 8, 4, 14);
        int bot = argb(alpha * 0.55f, 4, 2, 10);
        ctx.fillGradient(0, 0, sw, sh / 2, top, mid);
        ctx.fillGradient(0, sh / 2, sw, sh, mid, bot);
        ctx.fill(0, 0, sw, sh, argb(alpha * 0.12f, 0, 0, 0));
    }

    private static void renderCard(DrawContext ctx, int x, int y, int w, int h, float alpha, float glowPulse) {
        int shadow = argb(alpha * 0.35f, 0, 0, 0);
        ctx.fill(x + 4, y + 6, x + w + 4, y + h + 6, shadow);
        ctx.fill(x + 2, y + 3, x + w + 2, y + h + 3, argb(alpha * 0.2f, 0, 0, 0));

        int glow = argb(alpha * 0.22f * glowPulse, 220, 40, 70);
        ctx.fill(x - 2, y - 2, x + w + 2, y + h + 2, glow);

        ctx.fill(x, y, x + w, y + h, argb(alpha * 0.92f, 14, 14, 22));
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, argb(alpha * 0.75f, 22, 22, 32));

        ctx.fillGradient(x, y, x + w, y + 3, argb(alpha, 255, 70, 90), argb(alpha, 160, 50, 220));
        ctx.fillGradient(x, y + h - 3, x + w, y + h, argb(alpha, 80, 90, 255), argb(alpha, 255, 60, 100));

        int border = argb(alpha * 0.55f, 255, 255, 255);
        ctx.fill(x, y, x + w, y + 1, border);
        ctx.fill(x, y + h - 1, x + w, y + h, argb(alpha * 0.25f, 255, 255, 255));
        ctx.fill(x, y, x + 1, y + h, argb(alpha * 0.2f, 255, 255, 255));
        ctx.fill(x + w - 1, y, x + w, y + h, argb(alpha * 0.2f, 255, 255, 255));

        renderCornerAccent(ctx, x, y, alpha, true, true);
        renderCornerAccent(ctx, x + w, y, alpha, false, true);
        renderCornerAccent(ctx, x, y + h, alpha, true, false);
        renderCornerAccent(ctx, x + w, y + h, alpha, false, false);
    }

    private static void renderCornerAccent(DrawContext ctx, int x, int y, float alpha, boolean left, boolean top) {
        int c = argb(alpha, 255, 90, 110);
        int len = 10;
        int dx = left ? 0 : -len;
        int dy = top ? 0 : -len;
        ctx.fill(left ? x : x + dx, top ? y : y + dy, left ? x + len : x, top ? y + 1 : y + 1, c);
        ctx.fill(left ? x : x + dx, top ? y : y + dy, left ? x + 1 : x + 1, top ? y + len : y, c);
    }

    private static void renderImageVignette(DrawContext ctx, int x, int y, int w, int h, float alpha) {
        int edge = Math.max(8, Math.min(w, h) / 6);
        int dark = argb(alpha * 0.45f, 0, 0, 0);
        ctx.fillGradient(x, y, x + w, y + edge, dark, argb(0, 0, 0, 0));
        ctx.fillGradient(x, y + h - edge, x + w, y + h, argb(0, 0, 0, 0), dark);
        ctx.fill(x, y, x + edge, y + h, argb(alpha * 0.2f, 0, 0, 0));
        ctx.fill(x + w - edge, y, x + w, y + h, argb(alpha * 0.2f, 0, 0, 0));
        ctx.fill(x, y, x + w, y + h, argb(alpha * 0.18f, 0, 0, 0));
    }

    private static void renderMoggedLabel(
            DrawContext ctx,
            MinecraftClient client,
            int sw,
            int sh,
            float alpha,
            float intro
    ) {
        MoggedConfig cfg = MoggedConfig.get();
        Text label = OverlayTextStyle.styledLabel(cfg);

        int tw = client.textRenderer.getWidth(label);
        int th = client.textRenderer.fontHeight;
        int cx = (int) (cfg.textPosX * sw);
        int cy = (int) (cfg.textPosY * sh);

        int pillW = tw + 20;
        int pillH = th + 10;
        int px = cx - pillW / 2;
        int py = cy - pillH / 2;
        ctx.fill(px, py, px + pillW, py + pillH, argb(alpha * 0.72f * intro, 0, 0, 0));
        int accent = OverlayTextStyle.parseColor(cfg.textColorHex, 0xFFFF2222);
        int ar = (accent >> 16) & 0xFF;
        int ag = (accent >> 8) & 0xFF;
        int ab = accent & 0xFF;
        ctx.fill(px, py, px + pillW, py + 1, argb(alpha * 0.9f, ar, ag, ab));
        ctx.fill(px, py + pillH - 1, px + pillW, py + pillH, argb(alpha * 0.45f, ar / 2, ag / 2, 255));

        int tx = cx - tw / 2;
        int ty = cy - th / 2;

        int outline = argb(alpha * 0.85f, 0, 0, 0);
        for (int ox = -1; ox <= 1; ox++) {
            for (int oy = -1; oy <= 1; oy++) {
                if (ox == 0 && oy == 0) {
                    continue;
                }
                ctx.drawText(client.textRenderer, label, tx + ox, ty + oy, outline, false);
            }
        }

        int glowRgb = OverlayTextStyle.glowRgb(cfg);
        int glow = 0xFF000000 | (glowRgb & 0x00FFFFFF);
        int mainColor = OverlayTextStyle.parseColor(cfg.textColorHex, 0xFFFF2222);
        ctx.drawText(client.textRenderer, label, tx + 1, ty + 1, glow, false);
        ctx.drawText(client.textRenderer, label, tx, ty, mainColor, true);
    }

    public static void previewOverlay() {
        if (!MoggedConfig.get().overlayEnabled) {
            return;
        }
        overlayTicksMax = MoggedConfig.get().overlaySeconds * 20;
        showTicks = overlayTicksMax;
        FaceTextureManager.ensureLoaded();
    }

    private static float entryProgress(int ticks, int max) {
        int elapsed = max - ticks;
        if (elapsed >= INTRO_TICKS) {
            return 1f;
        }
        return elapsed / (float) INTRO_TICKS;
    }

    private static float easeOutCubic(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static float fadeAlpha(int ticks, int max) {
        if (ticks > max - FADE_TICKS) {
            return (max - ticks) / (float) FADE_TICKS;
        }
        if (ticks < FADE_TICKS) {
            return ticks / (float) FADE_TICKS;
        }
        return 1.0f;
    }

    private static int argb(float alpha, int r, int g, int b) {
        int a = MathHelper.clamp((int) (alpha * 255f), 0, 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
