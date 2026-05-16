package com.slayframe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.nio.file.Files;

public class MoggedMenuScreen extends Screen {

    private final Screen parent;
    private Text status = Text.literal("§7Click a button below — file explorer will open");
    private String selectedFaceName;
    private String selectedGapName;
    private boolean faceLoadAttempted;

    public MoggedMenuScreen() {
        this(null);
    }

    public MoggedMenuScreen(Screen parent) {
        super(Text.literal("SlayFrame"));
        this.parent = parent;
        refreshFileLabels();
    }

    private void refreshFileLabels() {
        MoggedConfig.load();
        var face = MoggedConfig.get().facePath();
        var gap = MoggedConfig.get().gapPath();
        selectedFaceName = Files.isRegularFile(face)
                ? face.getFileName().toString()
                : "default";
        selectedGapName = Files.isRegularFile(gap)
                ? gap.getFileName().toString()
                : "not set";
    }

    public void setSelectedFaceName(String name) {
        this.selectedFaceName = name;
    }

    public void setSelectedGapName(String name) {
        this.selectedGapName = name;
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
        refreshFileLabels();
        faceLoadAttempted = false;
        FaceTextureManager.reloadSafe();
        FaceTextureManager.reloadGapSafe();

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
                Text.literal("§eChoose face image §8(explorer)"),
                btn -> FaceFilePicker.open(this, FaceFilePicker.Target.FACE)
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
                Text.literal(MoggedConfig.get().grayFace ? "§7Grayscale face: §aON" : "§7Grayscale face: §cOFF"),
                btn -> {
                    MoggedConfig.get().grayFace = !MoggedConfig.get().grayFace;
                    MoggedConfig.save();
                    FaceTextureManager.reloadSafe();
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
                Text.literal("§eChoose gap image §8(explorer)"),
                btn -> FaceFilePicker.open(this, FaceFilePicker.Target.GAP)
        ).dimensions(cx - w / 2, y, w, h).build());

        y += gap;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§bPreview kill FX"),
                btn -> {
                    FaceTextureManager.reloadSafe();
                    if (client != null) {
                        client.setScreen(null);
                        KillOverlayManager.previewOverlay();
                    }
                }
        ).dimensions(cx - w / 2, y, 100, h).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("§7Reload"),
                btn -> {
                    FaceTextureManager.reloadSafe();
                    FaceTextureManager.reloadGapSafe();
                    GapPackManager.scheduleApply();
                    refreshFileLabels();
                    String err = FaceTextureManager.getLastFaceError();
                    setStatus(err.isEmpty()
                            ? Text.literal("§aReloaded — face OK")
                            : Text.literal("§cFace: " + err));
                }
        ).dimensions(cx - w / 2 + 108, y, 100, h).build());

        y += gap;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§cClose"),
                btn -> close()
        ).dimensions(cx - w / 2, y, w, h).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        SlayFrameScreens.drawPanelBackground(this, context);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (!FaceTextureManager.isReady() && !faceLoadAttempted) {
            faceLoadAttempted = true;
            FaceTextureManager.reloadSafe();
        }
        if (!FaceTextureManager.isGapReady() && Files.isRegularFile(MoggedConfig.get().gapPath())) {
            FaceTextureManager.reloadGapSafe();
        }

        super.render(context, mouseX, mouseY, delta);

        int cx = this.width / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, cx, 14, 0xFFFFFFFF);
        Text line2 = status;
        if (!FaceTextureManager.isReady()) {
            String err = FaceTextureManager.getLastFaceError();
            if (!err.isEmpty()) {
                line2 = Text.literal("§c" + err);
            }
        }
        context.drawCenteredTextWithShadow(this.textRenderer, line2, cx, 28, 0xFFCCCCCC);

        MoggedConfig cfg = MoggedConfig.get();
        int previewSize = 72;
        int spacing = 20;
        int previewTop = this.height - 118;

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("§7§lIn-game preview"),
                cx,
                previewTop - 14,
                0xFFCCCCCC
        );

        PreviewDraw.drawFaceSlot(
                context,
                this.textRenderer,
                cx - previewSize - spacing,
                previewTop,
                previewSize,
                selectedFaceName,
                cfg.overlayEnabled,
                FaceTextureManager.FACE_ID,
                FaceTextureManager.isReady(),
                FaceTextureManager.getTexWidth(),
                FaceTextureManager.getTexHeight()
        );

        boolean hasGapFile = Files.isRegularFile(cfg.gapPath());
        PreviewDraw.drawGapSlot(
                context,
                this.textRenderer,
                cx + previewSize + spacing,
                previewTop,
                previewSize,
                selectedGapName,
                cfg.customGapEnabled && hasGapFile,
                FaceTextureManager.GAP_PREVIEW_ID,
                hasGapFile && FaceTextureManager.isGapReady(),
                FaceTextureManager.getGapTexWidth(),
                FaceTextureManager.getGapTexHeight()
        );

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("§8Esc · M · /slayframe · Mods → SlayFrame"),
                cx,
                this.height - 10,
                0xFF888888
        );
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
