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

    public TextCustomizeScreen(Screen parent) {
        super(Text.literal("Overlay Text"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        MoggedConfig.load();
        MoggedConfig cfg = MoggedConfig.get();
        int cx = this.width / 2;
        int y = 40;
        int w = 200;

        textField = new TextFieldWidget(this.textRenderer, cx - w / 2, y, w, 20, Text.literal("Overlay text"));
        textField.setMaxLength(32);
        textField.setText(cfg.overlayText);
        textField.setPlaceholder(Text.literal("SLAYED"));
        addSelectableChild(textField);
        setInitialFocus(textField);

        y += 28;
        colorField = new TextFieldWidget(this.textRenderer, cx - w / 2, y, w, 20, Text.literal("Text color"));
        colorField.setMaxLength(8);
        colorField.setText(cfg.textColorHex);
        colorField.setPlaceholder(Text.literal("FF2222"));
        addSelectableChild(colorField);

        y += 28;
        glowField = new TextFieldWidget(this.textRenderer, cx - w / 2, y, w, 20, Text.literal("Glow color"));
        glowField.setMaxLength(8);
        glowField.setText(cfg.textGlowHex);
        glowField.setPlaceholder(Text.literal("FF283C"));
        addSelectableChild(glowField);

        y += 30;
        int presetX = cx - 93;
        Formatting[] presets = OverlayTextStyle.presetNames();
        for (int i = 0; i < presets.length; i++) {
            Formatting preset = presets[i];
            int bx = presetX + (i % 3) * 62;
            int by = y + (i / 3) * 24;
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("■").styled(s -> s.withColor(preset)),
                    btn -> {
                        colorField.setText(OverlayTextStyle.hexFromFormatting(preset));
                    }
            ).dimensions(bx, by, 58, 20).build());
        }

        y += 56;
        addDrawableChild(ButtonWidget.builder(
                Text.literal(cfg.textBold ? "§7Bold: §aON" : "§7Bold: §cOFF"),
                btn -> {
                    cfg.textBold = !cfg.textBold;
                    saveAndRebuild();
                }
        ).dimensions(cx - w / 2, y, w, 20).build());

        y += 24;
        addDrawableChild(ButtonWidget.builder(
                Text.literal(cfg.textItalic ? "§7Italic: §aON" : "§7Italic: §cOFF"),
                btn -> {
                    cfg.textItalic = !cfg.textItalic;
                    saveAndRebuild();
                }
        ).dimensions(cx - w / 2, y, w, 20).build());

        y += 24;
        addDrawableChild(ButtonWidget.builder(
                Text.literal(cfg.showOverlayText ? "§7Show text: §aON" : "§7Show text: §cOFF"),
                btn -> {
                    cfg.showOverlayText = !cfg.showOverlayText;
                    saveAndRebuild();
                }
        ).dimensions(cx - w / 2, y, w, 20).build());

        y += 28;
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

        y += 28;
        addDrawableChild(new SliderWidget(cx - w / 2, y, w, 20, Text.literal("Duration"), (cfg.overlaySeconds - 2) / 13.0) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                int sec = 2 + (int) Math.round(value * 13);
                setMessage(Text.literal("Duration: " + sec + "s"));
            }

            @Override
            protected void applyValue() {
                cfg.overlaySeconds = 2 + (int) Math.round(value * 13);
                MoggedConfig.save();
            }
        });

        y += 34;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§aSave & back"),
                btn -> {
                    applyFields();
                    MoggedConfig.save();
                    if (client != null) {
                        client.setScreen(parent);
                    }
                }
        ).dimensions(cx - w / 2, y, w, 20).build());

        y += 24;
        addDrawableChild(ButtonWidget.builder(
                Text.literal("§7Reset to default"),
                btn -> {
                    cfg.overlayText = "SLAYED";
                    cfg.textColorHex = "FF2222";
                    cfg.textGlowHex = "FF283C";
                    cfg.textBold = true;
                    cfg.textItalic = false;
                    cfg.showOverlayText = true;
                    cfg.textScale = 1.0f;
                    cfg.overlaySeconds = 5;
                    MoggedConfig.save();
                    clearAndInit();
                }
        ).dimensions(cx - w / 2, y, w, 20).build());
    }

    private void applyFields() {
        MoggedConfig cfg = MoggedConfig.get();
        cfg.overlayText = OverlayTextStyle.sanitize(textField.getText());
        cfg.textColorHex = colorField.getText().trim().replace("#", "");
        cfg.textGlowHex = glowField.getText().trim().replace("#", "");
    }

    private void saveAndRebuild() {
        applyFields();
        MoggedConfig.save();
        clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 16, 0xFFFFFF);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("§7Hex colors without #  ·  Live preview below"),
                this.width / 2,
                28,
                0xAAAAAA
        );
        textField.render(context, mouseX, mouseY, delta);
        colorField.render(context, mouseX, mouseY, delta);
        glowField.render(context, mouseX, mouseY, delta);

        renderPreview(context);
        super.render(context, mouseX, mouseY, delta);
    }

    private void renderPreview(DrawContext context) {
        applyFields();
        MoggedConfig cfg = MoggedConfig.get();
        if (!cfg.showOverlayText) {
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    Text.literal("§8(Text hidden on kill overlay)"),
                    this.width / 2,
                    this.height - 52,
                    0x888888
            );
            return;
        }

        Text label = OverlayTextStyle.styledLabel(cfg);
        int tw = this.textRenderer.getWidth(label);
        int th = this.textRenderer.fontHeight;
        float scale = cfg.textScale;
        int cx = this.width / 2;
        int cy = this.height - 56;

        context.getMatrices().push();
        context.getMatrices().translate(cx, cy, 0);
        context.getMatrices().scale(scale, scale, 1f);
        context.getMatrices().translate(-cx, -cy, 0);

        int tx = cx - tw / 2;
        int ty = cy - th / 2;
        int glow = 0xFF000000 | OverlayTextStyle.glowRgb(cfg);
        context.drawText(this.textRenderer, label, tx + 1, ty + 1, glow, false);
        context.drawTextWithShadow(this.textRenderer, label, tx, ty, 0xFFFFFFFF);
        context.getMatrices().pop();

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("§7Preview"),
                this.width / 2,
                this.height - 36,
                0xAAAAAA
        );
    }

    @Override
    public void close() {
        applyFields();
        MoggedConfig.save();
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
