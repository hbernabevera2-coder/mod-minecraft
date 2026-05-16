package com.slayframe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class TextCustomizeScreen extends Screen {

    private final Screen parent;
    private TextFieldWidget textField;
    private TextFieldWidget colorField;
    private TextFieldWidget glowField;

    private ButtonWidget boldButton;
    private ButtonWidget italicButton;
    private ButtonWidget showTextButton;

    public TextCustomizeScreen(Screen parent) {
        super(Text.literal("Overlay Text"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        MoggedConfig.load();
        FaceTextureManager.ensureLoaded();
        MoggedConfig cfg = MoggedConfig.get();
        int cx = this.width / 2;
        int y = 36;
        int w = 200;

        textField = new TextFieldWidget(this.textRenderer, cx - w / 2, y, w, 20, Text.literal("Overlay text"));
        textField.setMaxLength(32);
        textField.setText(cfg.overlayText);
        textField.setPlaceholder(Text.literal("SLAYED"));
        addDrawableChild(textField);
        setInitialFocus(textField);

        y += 26;
        colorField = new TextFieldWidget(this.textRenderer, cx - w / 2, y, w, 20, Text.literal("Text color"));
        colorField.setMaxLength(8);
        colorField.setText(cfg.textColorHex);
        colorField.setPlaceholder(Text.literal("FF2222"));
        addDrawableChild(colorField);

        y += 26;
        glowField = new TextFieldWidget(this.textRenderer, cx - w / 2, y, w, 20, Text.literal("Glow color"));
        glowField.setMaxLength(8);
        glowField.setText(cfg.textGlowHex);
        glowField.setPlaceholder(Text.literal("FF283C"));
        addDrawableChild(glowField);

        y += 28;
        int presetX = cx - 93;
        Formatting[] presets = OverlayTextStyle.presetNames();
        for (int i = 0; i < presets.length; i++) {
            Formatting preset = presets[i];
            int bx = presetX + (i % 3) * 62;
            int by = y + (i / 3) * 22;
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("■").styled(s -> s.withColor(preset)),
                    btn -> colorField.setText(OverlayTextStyle.hexFromFormatting(preset))
            ).dimensions(bx, by, 58, 18).build());
        }

        y += 50;
        boldButton = addDrawableChild(ButtonWidget.builder(
                toggleLabel("Bold", cfg.textBold),
                btn -> {
                    cfg.textBold = !cfg.textBold;
                    applyFields();
                    MoggedConfig.save();
                    boldButton.setMessage(toggleLabel("Bold", cfg.textBold));
                }
        ).dimensions(cx - w / 2, y, 98, 20).build());

        italicButton = addDrawableChild(ButtonWidget.builder(
                toggleLabel("Italic", cfg.textItalic),
                btn -> {
                    cfg.textItalic = !cfg.textItalic;
                    applyFields();
                    MoggedConfig.save();
                    italicButton.setMessage(toggleLabel("Italic", cfg.textItalic));
                }
        ).dimensions(cx + 2, y, 98, 20).build());

        y += 24;
        showTextButton = addDrawableChild(ButtonWidget.builder(
                toggleLabel("Show text", cfg.showOverlayText),
                btn -> {
                    cfg.showOverlayText = !cfg.showOverlayText;
                    applyFields();
                    MoggedConfig.save();
                    showTextButton.setMessage(toggleLabel("Show text", cfg.showOverlayText));
                }
        ).dimensions(cx - w / 2, y, w, 20).build());

        y += 26;
        addDrawableChild(new SliderWidget(cx - w / 2, y, w, 20, Text.literal("Horizontal"), (cfg.textPosX - 0.05f) / 0.9f) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                float pos = 0.05f + (float) value * 0.9f;
                setMessage(Text.literal(String.format("Horizontal: %.0f%%", pos * 100)));
            }

            @Override
            protected void applyValue() {
                cfg.textPosX = 0.05f + (float) value * 0.9f;
                MoggedConfig.save();
            }
        });

        y += 24;
        addDrawableChild(new SliderWidget(cx - w / 2, y, w, 20, Text.literal("Vertical"), (cfg.textPosY - 0.08f) / 0.84f) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                float pos = 0.08f + (float) value * 0.84f;
                setMessage(Text.literal(String.format("Vertical: %.0f%%", pos * 100)));
            }

            @Override
            protected void applyValue() {
                cfg.textPosY = 0.08f + (float) value * 0.84f;
                MoggedConfig.save();
            }
        });

        y += 26;
        addDrawableChild(new SliderWidget(cx - w / 2, y, w, 20, Text.literal("Text scale"), (cfg.textScale - 0.5f) / 1.5f) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                float scale = 0.5f + (float) value * 1.5f;
                setMessage(Text.literal(String.format("Text scale: %.1fx", scale)));
            }

            @Override
            protected void applyValue() {
                cfg.textScale = 0.5f + (float) value * 1.5f;
                MoggedConfig.save();
            }
        });

        y += 30;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§aSave & back"),
                btn -> goBack()
        ).dimensions(cx - w / 2, y, w, 20).build());

        y += 24;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§7Reset"),
                btn -> {
                    cfg.overlayText = "SLAYED";
                    cfg.textColorHex = "FF2222";
                    cfg.textGlowHex = "FF283C";
                    cfg.textBold = true;
                    cfg.textItalic = false;
                    cfg.showOverlayText = true;
                    cfg.textScale = 1.0f;
                    cfg.textPosX = 0.5f;
                    cfg.textPosY = 0.72f;
                    cfg.overlaySeconds = 5;
                    MoggedConfig.save();
                    if (client != null) {
                        client.execute(this::init);
                    }
                }
        ).dimensions(cx - w / 2, y, w, 20).build());
    }

    private static Text toggleLabel(String name, boolean on) {
        return Text.literal(on ? "§7" + name + ": §aON" : "§7" + name + ": §cOFF");
    }

    private void applyFields() {
        MoggedConfig cfg = MoggedConfig.get();
        cfg.overlayText = OverlayTextStyle.sanitize(textField.getText());
        cfg.textColorHex = colorField.getText().trim().replace("#", "");
        cfg.textGlowHex = glowField.getText().trim().replace("#", "");
        cfg.normalize();
    }

    private MoggedConfig previewConfig() {
        MoggedConfig cfg = MoggedConfig.get();
        MoggedConfig preview = new MoggedConfig();
        preview.overlayText = OverlayTextStyle.sanitize(textField.getText());
        preview.textColorHex = colorField.getText().trim().replace("#", "");
        preview.textGlowHex = glowField.getText().trim().replace("#", "");
        preview.textBold = cfg.textBold;
        preview.textItalic = cfg.textItalic;
        preview.showOverlayText = cfg.showOverlayText;
        preview.textScale = cfg.textScale;
        preview.textPosX = cfg.textPosX;
        preview.textPosY = cfg.textPosY;
        preview.normalize();
        return preview;
    }

    private void goBack() {
        applyFields();
        MoggedConfig.save();
        if (client != null) {
            client.setScreen(parent);
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        SlayFrameScreens.drawPanelBackground(this, context);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("§7Drag sliders to place text on screen"),
                this.width / 2,
                24,
                0xFFAAAAAA
        );
        renderPreview(context);
    }

    private void renderPreview(DrawContext context) {
        MoggedConfig cfg = previewConfig();
        int boxW = Math.min(200, this.width - 40);
        int boxH = (int) (boxW * 0.56f);
        int bx = this.width / 2 - boxW / 2;
        int by = this.height - boxH - 28;

        context.fill(bx - 2, by - 2, bx + boxW + 2, by + boxH + 2, 0xFF3A3A50);
        context.fill(bx, by, bx + boxW, by + boxH, 0xFF12121C);
        context.fill(bx + boxW / 2 - 1, by, bx + boxW / 2 + 1, by + boxH, 0x22FFFFFF);
        context.fill(bx, by + boxH / 2 - 1, bx + boxW, by + boxH / 2 + 1, 0x22FFFFFF);

        int faceSize = boxW / 3;
        int fx = bx + boxW / 2 - faceSize / 2;
        int fy = by + boxH / 2 - faceSize / 2;
        context.fill(fx - 2, fy - 2, fx + faceSize + 2, fy + faceSize + 2, 0xFF252535);
        if (FaceTextureManager.isReady()) {
            int tw = FaceTextureManager.getTexWidth();
            int th = FaceTextureManager.getTexHeight();
            GuiTextures.draw(
                    context,
                    FaceTextureManager.FACE_ID,
                    fx,
                    fy,
                    0f,
                    0f,
                    faceSize,
                    faceSize,
                    tw,
                    th,
                    0xFFFFFFFF
            );
        } else {
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    Text.literal("§8face"),
                    fx + faceSize / 2,
                    fy + faceSize / 2 - 4,
                    0xFF666666
            );
        }

        if (!cfg.showOverlayText) {
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    Text.literal("§8Text hidden"),
                    this.width / 2,
                    by + boxH + 6,
                    0xFF888888
            );
            return;
        }

        Text label = OverlayTextStyle.styledLabel(cfg);
        int tw = this.textRenderer.getWidth(label);
        int th = this.textRenderer.fontHeight;
        int tx = bx + (int) (cfg.textPosX * boxW) - tw / 2;
        int ty = by + (int) (cfg.textPosY * boxH) - th / 2;

        int glow = 0xFF000000 | OverlayTextStyle.glowRgb(cfg);
        int mainColor = OverlayTextStyle.parseColor(cfg.textColorHex, 0xFFFF2222);
        context.drawText(this.textRenderer, label, tx + 1, ty + 1, glow, false);
        context.drawText(this.textRenderer, label, tx, ty, mainColor, true);

        int mx = bx + (int) (cfg.textPosX * boxW);
        int my = by + (int) (cfg.textPosY * boxH);
        context.fill(mx - 2, my - 2, mx + 3, my + 3, 0xFFFFD700);

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal(String.format("§7Position %.0f%% · %.0f%%", cfg.textPosX * 100, cfg.textPosY * 100)),
                this.width / 2,
                by + boxH + 6,
                0xFFAAAAAA
        );
    }

    @Override
    public void close() {
        goBack();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
