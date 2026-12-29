package net.anas.absolutemastery.client;

import net.anas.absolutemastery.AbsoluteMastery;
import net.anas.absolutemastery.Skill;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

import java.util.Locale;

/** The skills that have just become better, in the corner of the screen, and a banner for what they unlock. */
final class ProgressBars implements HudElement {
    /** Ticks that a skill stays after it has grown, and that it needs to slide in or out. */
    private static final float STAY = 60, SLIDE = 8;

    private final float[] practice = new float[Skill.values().length];
    /** Runs after the practice. */
    private final float[] shown = new float[this.practice.length];
    private final float[] appeared = new float[this.practice.length];
    private final float[] grown = new float[this.practice.length];
    private final Banner banner = new Banner();
    private LocalPlayer player;
    private float last;

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        float now = player.tickCount + delta.getGameTimeDeltaPartialTick(false);
        boolean arrived = this.player != player || player.tickCount < 20; // joined or died: nothing was learned
        if (arrived) {
            this.player = player;
            this.banner.clear();
        }
        float follow = 1 - (float) Math.exp((this.last - now) * 0.25F);
        this.last = now;
        float row = 0;
        for (Skill skill : Skill.values()) {
            int i = skill.ordinal();
            float practice = AbsoluteMastery.practice(player, skill);
            if (arrived) {
                this.shown[i] = practice;
                this.grown[i] = -STAY;
            } else if (practice > this.practice[i]) {
                if (now - this.grown[i] >= STAY) {
                    this.appeared[i] = now;
                }
                this.grown[i] = now;
                if (Skill.rank((int) practice) > Skill.rank((int) this.practice[i])) {
                    this.announce(skill, (int) practice);
                }
            }
            this.practice[i] = practice;
            this.shown[i] = Mth.lerp(follow, this.shown[i], practice);
            float age = now - this.grown[i];
            if (age < STAY) {
                float in = Math.min(Holo.ease((now - this.appeared[i]) / SLIDE), Holo.ease((STAY - age) / SLIDE));
                draw(graphics, font, skill, this.shown[i] / Skill.MAX_LEVEL, 6 - 160 * (1 - in), 6 + 32 * row, Math.max(0, 1 - age / 10), now);
                row += in;
            }
        }
        FabricLoader.getInstance().getObjectShare().put("absolute-mastery:rows", row); // The Absolute Defending goes on below
        this.banner.draw(graphics, font, now);
    }

    private void announce(Skill skill, int level) {
        if (level == Skill.MAX_LEVEL) {
            this.banner.add(skill.getSerializedName(), skill.label + " mastered", skill.gain(level), skill.color);
        } else {
            String[] technique = skill.technique(level).split(": ", 2);
            this.banner.add(skill.getSerializedName(), technique[0], skill.label + ": " + technique[1], skill.color);
        }
    }

    private static void draw(GuiGraphicsExtractor graphics, Font font, Skill skill, float part, float x, float y, float glow, float now) {
        part = part > 0.995F ? 1 : part;
        Holo.art(graphics, "card", x + 79, y + 15, 150, 29, 0, Holo.fade(Holo.DARK, 0.75F));
        Holo.art(graphics, "card_edge", x + 79, y + 15, 150, 29, 0, Holo.fade(skill.color, 0.7F + 0.3F * glow));
        Holo.medallion(graphics, skill.getSerializedName(), x + 15, y + 15, 25, part, skill.color, glow, 1, now);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.text(font, skill.label.toUpperCase(Locale.ROOT), 36, 6, -1);
        String percent = part == 1 ? "MAX" : (int) (part * Skill.MAX_LEVEL) + "%";
        graphics.text(font, percent, 134 - font.width(percent), 6, Holo.bright(skill.color, 0.2F + 0.6F * glow));
        graphics.pose().popMatrix();
        Holo.bar(graphics, x + 36, y + 21, 94, 5, 32, part, skill.color, 1);
        // where the technique begins
        Holo.art(graphics, "hex", x + 36 + 94F * Skill.TECHNIQUE / Skill.MAX_LEVEL, y + 21, 7, 0, part * Skill.MAX_LEVEL < Skill.TECHNIQUE ? 0xFF9AA2B4 : -1);
    }
}
