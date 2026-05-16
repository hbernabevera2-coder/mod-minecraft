package com.slayframe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class MoggedMenuScreen extends Screen {

    private final Screen parent;
    private Text status = Text.literal("§7Pick images and toggle features below");

    public MoggedMenuScreen() {
        this(null);
    }

    public MoggedMenuScreen(Screen parent) {
        super(Text.literal("SlayFrame"));
        this.parent = parent;
    }

    @Override
    public void close() {
        if (this.client != null && parent != null) {
            this.client.setScreen(parent);
        } else {
            super.close();
        }
    }

    public void setStatus(Text text) {
        this.status = text;
    }

    public void rebuild() {
        if (this.client != null) {
            this.client.execute(this::clearAndInit);
        }
    }

    @Override
    protected void init() {
        MoggedConfig.load();
        int cx = this.width / 2;
        int y = this.height / 2 - 130;
        int w = 220;
        int h = 20;
        int gap = 22;

        addDrawableChild(ButtonWidget.builder(
                Text.literal(MoggedConfig.get().overlayEnabled
                        ? "§7Kill overlay: §aON"
                        : "§7Kill overlay: §cOFF"),
                btn -> {
                    MoggedConfig.get().overlayEnabled = !MoggedConfig.get().overlayEnabled;
                    MoggedConfig.save();
                    rebuild();
                }
        ).dimensions(cx - w / 2, y, w, h).build());

        y += gap;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§eCustomize overlay text"),
                btn -> {
                    if (client != null) {
                        client.setScreen(new TextCustomizeScreen(this));
                    }
                }
        ).dimensions(cx - w / 2, y, w, h).build());

        y += gap;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§eChoose face image"),
                btn -> FaceFilePicker.open(this, FaceFilePicker.Target.FACE)
        ).dimensions(cx - w / 2, y, w, h).build());

        y += gap;
        addDrawableChild(ButtonWidget.builder(
                Text.literal(MoggedConfig.get().grayFace ? "§7Grayscale face: §aON" : "§7Grayscale face: §cOFF"),
                btn -> {
                    MoggedConfig.get().grayFace = !MoggedConfig.get().grayFace;
                    MoggedConfig.save();
                    FaceTextureManager.scheduleReload();
                    setStatus(Text.literal("§aGrayscale: " + (MoggedConfig.get().grayFace ? "ON" : "OFF")));
                    rebuild();
                }
        ).dimensions(cx - w / 2, y, w, h).build());

        y += gap;
        addDrawableChild(new SliderWidget(cx - w / 2, y, w, h, Text.literal("Aura volume"), MoggedConfig.get().auraVolume / 2.0) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(Text.literal(String.format("Aura volume: %.0f%%", value * 200)));
            }

            @Override
            protected void applyValue() {
                MoggedConfig.get().auraVolume = (float) (value * 2.0);
                MoggedConfig.save();
            }
        });

        y += gap;
        addDrawableChild(ButtonWidget.builder(
                Text.literal(MoggedConfig.get().auraSound ? "§7Aura sound: §aON" : "§7Aura sound: §cOFF"),
                btn -> {
                    MoggedConfig.get().auraSound = !MoggedConfig.get().auraSound;
                    MoggedConfig.save();
                    rebuild();
                }
        ).dimensions(cx - w / 2, y, w, h).build());

        y += gap + 4;
        addDrawableChild(ButtonWidget.builder(
                Text.literal(MoggedConfig.get().customGapEnabled
                        ? "§7Custom gap texture: §aON"
                        : "§7Custom gap texture: §cOFF"),
                btn -> {
                    MoggedConfig.get().customGapEnabled = !MoggedConfig.get().customGapEnabled;
                    MoggedConfig.save();
                    GapPackManager.scheduleApply();
                    rebuild();
                }
        ).dimensions(cx - w / 2, y, w, h).build());

        y += gap;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§eChoose gap image"),
                btn -> FaceFilePicker.open(this, FaceFilePicker.Target.GAP)
        ).dimensions(cx - w / 2, y, w, h).build());

        y += gap;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§7Reload all"),
                btn -> {
                    FaceTextureManager.scheduleReload();
                    GapPackManager.scheduleApply();
                    setStatus(Text.literal("§aReloaded"));
                }
        ).dimensions(cx - w / 2, y, 100, h).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("§cClose"),
                btn -> close()
        ).dimensions(cx - w / 2 + 108, y, 100, h).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);

        int cx = this.width / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, cx, 18, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, status, cx, 32, 0xCCCCCC);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("§8Esc · M · /slayframe · Mods → SlayFrame"),
                cx,
                this.height - 28,
                0x888888
        );

        int maxPreview = 56;
        int texW = FaceTextureManager.getTexWidth();
        int texH = FaceTextureManager.getTexHeight();
        float pFit = (texW > 0 && texH > 0)
                ? Math.min(maxPreview / (float) texW, maxPreview / (float) texH)
                : 1f;
        int previewW = Math.max(1, (int) ((texW > 0 ? texW : maxPreview) * pFit));
        int previewH = Math.max(1, (int) ((texH > 0 ? texH : maxPreview) * pFit));
        int px = cx - previewW / 2;
        int py = this.height - 78;
        context.fill(px - 2, py - 2, px + previewW + 2, py + previewH + 2, 0xFF202030);
        if (FaceTextureManager.isReady() && texW > 0 && texH > 0) {
            context.drawTexture(
                    net.minecraft.client.render.RenderLayer::getGuiTextured,
                    FaceTextureManager.FACE_ID,
                    px,
                    py,
                    0.0f,
                    0.0f,
                    previewW,
                    previewH,
                    texW,
                    texH,
                    texW,
                    texH,
                    0xFFFFFFFF
            );
        }
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Face preview"), cx, py + previewH + 4, 0xAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
