package net.anas.absolutemastery.client;

import net.anas.absolutemastery.AbsoluteMastery;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/** Draws with light. All pictures are white and take on the color of what they stand for. */
final class Holo {
    static final int DARK = 0xE8090B14;

    private Holo() {
    }

    /** A picture around a point, turned by radians. */
    static void art(GuiGraphicsExtractor graphics, String name, float x, float y, float width, float height, float turn, int color) {
        if (ARGB.alpha(color) == 0) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y).rotate(turn).scale(width / 64, height / 64);
        graphics.blit(RenderPipelines.GUI_TEXTURED, AbsoluteMastery.id("textures/gui/" + name + ".png"), -32, -32, 0, 0, 64, 64, 64, 64, color);
        graphics.pose().popMatrix();
    }

    static void art(GuiGraphicsExtractor graphics, String name, float x, float y, float size, float turn, int color) {
        art(graphics, name, x, y, size, size, turn, color);
    }

    static int fade(int color, float alpha) {
        return ARGB.color(Mth.clamp(alpha, 0, 1), color);
    }

    /** Between the color and white. */
    static int bright(int color, float white) {
        return ARGB.srgbLerp(white, ARGB.opaque(color), -1);
    }

    /** From 0 to 1, fast at first. */
    static float ease(float part) {
        float left = 1 - Mth.clamp(part, 0, 1);
        return 1 - left * left * left;
    }

    /** Small lights on a circle, or on a part of it: radians from the top. */
    static void gauge(GuiGraphicsExtractor graphics, float x, float y, float radius, float from, float sweep, int lights, float part, int color, float alpha) {
        float wide = Math.abs(sweep) * radius / lights * 1.45F;
        for (int i = 0; i < lights; i++) {
            float angle = from + sweep * (i + 0.5F) / lights;
            float lit = Mth.clamp(part * lights - i, 0, 1);
            art(graphics, "light", x + radius * Mth.sin(angle), y - radius * Mth.cos(angle), wide, radius * 0.12F + 2, angle, fade(bright(color, 0.35F * lit), alpha * (0.2F + 0.8F * lit)));
        }
    }

    /** The same in a line. */
    static void bar(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int lights, float part, int color, float alpha) {
        for (int i = 0; i < lights; i++) {
            float lit = Mth.clamp(part * lights - i, 0, 1);
            art(graphics, "light", x + width * (i + 0.5F) / lights, y, width / lights * 1.45F, height, 0, fade(bright(color, 0.35F * lit), alpha * (0.2F + 0.8F * lit)));
        }
    }

    /** An icon in a hexagon, and around it how far it has come: from 0 to 1. */
    static void medallion(GuiGraphicsExtractor graphics, String icon, float x, float y, float size, float part, int color, float glow, float alpha, float time) {
        float known = part > 0 ? 1 : 0.45F;
        art(graphics, "glow", x, y, size * 2.6F, 0, fade(color, alpha * (0.12F * part + 0.75F * glow)));
        art(graphics, "hex", x, y, size, 0, fade(DARK, alpha * 0.9F));
        art(graphics, "hex_shine", x, y, size, 0, fade(color, alpha * known * (0.35F + 0.5F * glow)));
        art(graphics, "hex_edge", x, y, size, 0, fade(bright(color, 0.5F * glow), alpha * known));
        art(graphics, "icon/" + icon, x, y, size * 0.62F, 0, fade(bright(color, 0.45F + 0.4F * glow), alpha * known));
        gauge(graphics, x, y, size * 0.6F, 0, Mth.TWO_PI, 24, part, color, alpha);
        if (part >= 1) {
            art(graphics, "orbit", x, y, size * 1.62F, time * 0.03F, fade(color, alpha * 0.85F));
        }
    }

    /** Capitals with air between them. The place is that of the left end, or of the middle. */
    static void caps(GuiGraphicsExtractor graphics, Font font, String text, float x, float y, float size, float gap, boolean centered, int color) {
        if (ARGB.alpha(color) < 8) {
            return; // the font would take that for a color without alpha
        }
        String capitals = text.toUpperCase(java.util.Locale.ROOT);
        graphics.pose().pushMatrix();
        graphics.pose().translate(centered ? x - width(font, text, size, gap) / 2 : x, y).scale(size, size);
        for (int i = 0; i < capitals.length(); i++) {
            String letter = capitals.substring(i, i + 1);
            graphics.text(font, letter, 0, 0, color);
            graphics.pose().translate(font.width(letter) + gap, 0);
        }
        graphics.pose().popMatrix();
    }

    static float width(Font font, String text, float size, float gap) {
        return size * (font.width(text.toUpperCase(java.util.Locale.ROOT)) + gap * (text.length() - 1));
    }
}
