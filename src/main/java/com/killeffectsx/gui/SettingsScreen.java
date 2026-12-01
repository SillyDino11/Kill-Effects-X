package com.killeffectsx.gui;

import com.killeffectsx.EffectType;
import com.killeffectsx.KillConfig;
import com.killeffectsx.KillTracker;
import com.killeffectsx.WeaponType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

public class SettingsScreen extends Screen {
    private static final int TOP = 40;
    private static final int ROW = 22;

    private final Screen parent;

    public SettingsScreen(Screen parent) {
        super(Text.literal("Kill Effects X"));
        this.parent = parent;
    }

    private static Text effectLabel(KillConfig cfg, WeaponType wt) {
        return Text.literal(cfg.effectFor(wt).label);
    }

    @Override
    protected void init() {
        KillConfig cfg = KillConfig.get();
        int left = this.width / 2 - 210;
        int right = this.width / 2 + 16;

        // ---- left column: one row per weapon
        int i = 0;
        for (WeaponType wt : WeaponType.values()) {
            int y = TOP + i * ROW;
            ButtonWidget effectBtn = ButtonWidget.builder(effectLabel(cfg, wt), b -> {
                cfg.effects.put(wt, cfg.effectFor(wt).next(1));
                b.setMessage(effectLabel(cfg, wt));
            }).dimensions(left + 74, y, 104, 20).build();
            this.addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
                cfg.effects.put(wt, cfg.effectFor(wt).next(-1));
                effectBtn.setMessage(effectLabel(cfg, wt));
            }).dimensions(left + 56, y, 16, 20).build());
            this.addDrawableChild(effectBtn);

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Test"), b -> {
                EffectType t = cfg.effectFor(wt);
                this.client.setScreen(null);
                KillTracker.preview(t);
            }).dimensions(left + 180, y, 34, 20).build());
            i++;
        }

        // ---- right column: global settings
        int y = TOP;
        this.addDrawableChild(ButtonWidget.builder(onOff("Kill Effects", cfg.enabled), b -> {
            cfg.enabled = !cfg.enabled;
            b.setMessage(onOff("Kill Effects", cfg.enabled));
        }).dimensions(right, y, 180, 20).build());
        y += ROW;

        this.addDrawableChild(new FloatSlider(right, y, 180, 20, "Intensity", 0.25f, 3.0f, cfg.intensity,
                v -> cfg.intensity = v));
        y += ROW;

        this.addDrawableChild(new FloatSlider(right, y, 180, 20, "Volume", 0.0f, 1.5f, cfg.volume,
                v -> cfg.volume = v));
        y += ROW;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Targets: " + cfg.targets.label), b -> {
            KillConfig.Targets[] all = KillConfig.Targets.values();
            cfg.targets = all[(cfg.targets.ordinal() + 1) % all.length];
            b.setMessage(Text.literal("Targets: " + cfg.targets.label));
        }).dimensions(right, y, 180, 20).build());
        y += ROW;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Beacon Color: " + colorName(cfg)), b -> {
            cfg.colorIndex = (cfg.colorIndex + 1) % KillConfig.COLORS.length;
            b.setMessage(Text.literal("Beacon Color: " + colorName(cfg)));
        }).dimensions(right, y, 180, 20).build());
        y += ROW;

        this.addDrawableChild(ButtonWidget.builder(onOff("Ban Hammer Chat Message", cfg.banMessage), b -> {
            cfg.banMessage = !cfg.banMessage;
            b.setMessage(onOff("Ban Hammer Chat Message", cfg.banMessage));
        }).dimensions(right, y, 180, 20).build());

        // ---- done
        int doneY = Math.min(this.height - 24, TOP + WeaponType.values().length * ROW + 4);
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> this.close())
                .dimensions(this.width / 2 - 100, doneY, 200, 20).build());
    }

    private static Text onOff(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    private static String colorName(KillConfig cfg) {
        return KillConfig.COLOR_NAMES[Math.floorMod(cfg.colorIndex, KillConfig.COLOR_NAMES.length)];
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Click an effect to cycle forward, \"<\" to go back. \"Test\" plays it in front of you."),
                this.width / 2, 26, 0xAAAAAA);
        int left = this.width / 2 - 210;
        int i = 0;
        for (WeaponType wt : WeaponType.values()) {
            ctx.drawTextWithShadow(this.textRenderer, Text.literal(wt.label), left, TOP + i * ROW + 6, 0xFFFFFF);
            i++;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        KillConfig.save();
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }

    private static final class FloatSlider extends SliderWidget {
        private final String label;
        private final float min, max;
        private final Consumer<Float> setter;

        FloatSlider(int x, int y, int w, int h, String label, float min, float max, float current, Consumer<Float> setter) {
            super(x, y, w, h, Text.empty(), (current - min) / (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.setter = setter;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            float v = min + (max - min) * (float) this.value;
            setMessage(Text.literal(label + ": " + String.format("%.2f", v)));
        }

        @Override
        protected void applyValue() {
            setter.accept(min + (max - min) * (float) this.value);
        }
    }
}
