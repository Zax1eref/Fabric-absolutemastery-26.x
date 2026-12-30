package net.anas.absolutemastery.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/** The player in a circle of medallions, and beside it what the chosen one does. */
abstract class Wheel extends Screen {
    /** Everything has its place on a field of this size, which is made as large as the window allows. */
    private static final int WIDTH = 480, HEIGHT = 270;
    private static final float X = 146, Y = 135, RADIUS = 106;
    private static final int LEFT = 286, TEXT = 172;

    /** @param part how far it has come, from 0 to 1 */
    record Entry(String icon, String name, int color, float part, String status, List<Section> sections) {
    }

    record Section(String caption, String text, boolean lit) {
    }

    private final KeyMapping key;
    private final String caption;
    private int chosen;
    private int color;
    private float since;
    private float last;
    /** Whether the mouse is over the switch for the armor. */
    private boolean over;

    Wheel(String title, String caption, KeyMapping key, int chosen) {
        super(Component.literal(title));
        this.key = key;
        this.caption = caption;
        this.chosen = chosen;
    }

    abstract int size();

    abstract Entry entry(int index);

    /** What stands at the lower end. */
    abstract String summary();

    /** Puts on the player what belongs to the chosen one. */
    abstract void dress(AvatarRenderState state, int chosen, float age);

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        float now = this.minecraft.player.tickCount + this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        var window = this.minecraft.getWindow();
        float fit = Math.min(window.getWidth() / (float) WIDTH, window.getHeight() / (float) HEIGHT);
        float zoom = (fit < 2 ? fit : (int) fit) / window.getGuiScale(); // letters of whole pixels, unless they became too small
        float left = (this.width / zoom - WIDTH) / 2, top = (this.height / zoom - HEIGHT) / 2;
        for (int i = 0; i < this.size(); i++) {
            if (Mth.lengthSquared(mouseX / zoom - left - this.x(i), mouseY / zoom - top - this.y(i)) < 15 * 15) {
                this.choose(i, now);
            }
        }
        this.over = Math.abs(mouseX / zoom - left - X) < 70 && Math.abs(mouseY / zoom - top - 263) < 7;
        Entry entry = this.entry(this.chosen);
        if (this.last == 0) {
            this.color = ARGB.opaque(entry.color);
            this.since = now;
        } else {
            this.color = ARGB.srgbLerp(1 - (float) Math.exp((this.last - now) * 0.35F), this.color, ARGB.opaque(entry.color));
        }
        this.last = now;
        float age = now - this.since;

        graphics.fill(0, 0, this.width, this.height, 0xB805060C);
        Holo.art(graphics, "honeycomb", this.width / 2F, this.height / 2F, this.width, this.height, 0, Holo.fade(this.color, 0.2F));
        Holo.art(graphics, "edges", this.width / 2F, this.height / 2F, this.width, this.height, 0, Holo.fade(this.color, 0.22F));
        graphics.pose().pushMatrix();
        graphics.pose().scale(zoom, zoom).translate(left, top);
        Holo.art(graphics, "glow", X, Y, 330, 0, Holo.fade(this.color, 0.4F));
        Holo.art(graphics, "rays", X, Y, 250, now * 0.004F, Holo.fade(this.color, 0.22F));
        Holo.art(graphics, "ring", X, Y, 2 * RADIUS / 0.95F, now * 0.003F, Holo.fade(this.color, 0.65F));
        Holo.art(graphics, "orbit", X, Y, 170, now * -0.006F, Holo.fade(this.color, 0.3F));
        // from the chosen one to the player
        float angle = this.angle(this.chosen);
        float reach = Holo.ease(age / 8);
        Holo.art(graphics, "beam", X + 62 * Mth.sin(angle), Y - 62 * Mth.cos(angle), 86 * reach, 14, angle + Mth.HALF_PI, Holo.fade(Holo.bright(this.color, 0.4F), 0.8F));
        // the platform, seen from the side
        graphics.pose().pushMatrix();
        graphics.pose().translate(X, Y + 58).scale(1, 0.26F);
        Holo.art(graphics, "glow", 0, 0, 150, 0, Holo.fade(this.color, 0.9F));
        Holo.art(graphics, "orbit", 0, 0, 112, now * 0.02F, this.color);
        Holo.art(graphics, "ring", 0, 0, 150, now * -0.012F, Holo.fade(this.color, 0.8F));
        graphics.pose().popMatrix();
        graphics.pose().popMatrix();

        graphics.nextStratum();
        this.player(graphics, now, age, zoom, left, top);
        graphics.nextStratum();

        graphics.pose().pushMatrix();
        graphics.pose().scale(zoom, zoom).translate(left, top);
        for (int i = 0; i < this.size(); i++) {
            Entry other = this.entry(i);
            float glow = i == this.chosen ? 0.85F + 0.15F * Mth.sin(now * 0.15F) : 0;
            Holo.medallion(graphics, other.icon, this.x(i), this.y(i), i == this.chosen ? 27 + 4 * reach : 27, other.part, other.color, glow, 1, now);
        }
        Holo.caps(graphics, this.font, "[Space] Armor " + (ArmorSwitch.hidden() ? "hidden" : "shown"), X, 259, 1, 1, true, this.over ? -1 : ArmorSwitch.hidden() ? 0xFF8A90A0 : Holo.bright(this.color, 0.35F));
        this.describe(graphics, entry, age);
        graphics.pose().popMatrix();
    }

    private void player(GuiGraphicsExtractor graphics, float now, float age, float zoom, float left, float top) {
        AvatarRenderState state = (AvatarRenderState) this.minecraft.getEntityRenderDispatcher().extractEntity(this.minecraft.player, 1);
        state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.nameTag = null;
        state.isCrouching = false;
        state.bodyRot = 150 + now * 1.6F;
        state.yRot = 0;
        state.xRot = 0;
        state.walkAnimationSpeed = 0;
        if (!ArmorSwitch.hidden()) {
            this.dress(state, this.chosen, age);
        }
        float x = (left + X) * zoom, y = (top + Y) * zoom, half = 98 * zoom;
        graphics.entity(state, 58 * zoom, new Vector3f(0, 0.98F, 0), new Quaternionf().rotateZ(Mth.PI).rotateX(-0.12F), null,
                (int) (x - half), (int) (y - half), (int) (x + half), (int) (y + half));
    }

    private void describe(GuiGraphicsExtractor graphics, Entry entry, float age) {
        Holo.art(graphics, "panel", LEFT + TEXT / 2F, Y, 194, 236, 0, Holo.fade(Holo.DARK, 0.88F));
        Holo.art(graphics, "panel_edge", LEFT + TEXT / 2F, Y, 194, 236, 0, this.color);
        Holo.caps(graphics, this.font, this.title.getString(), LEFT + TEXT / 2F, 27, 1, 2, true, 0xFFB8C0D0);
        Holo.art(graphics, "beam", LEFT + TEXT / 2F, 40, 190, 8, 0, this.color);
        float size = Math.min(2, TEXT / Holo.width(this.font, entry.name, 1, 1));
        Holo.caps(graphics, this.font, entry.name, LEFT, 48, size, 1, false, Holo.bright(this.color, 0.35F));
        Holo.bar(graphics, LEFT, 72, TEXT, 7, 40, entry.part * Holo.ease(age / 12), entry.color, 1);
        graphics.text(this.font, entry.status, LEFT, 79, -1);
        graphics.text(this.font, this.caption, LEFT + TEXT - this.font.width(this.caption), 79, 0xFF8A90A0);
        int y = 95;
        int letters = (int) (age * 7); // they appear one after the other
        for (Section section : entry.sections) {
            if (letters <= 0) {
                break;
            }
            Holo.art(graphics, "hex", LEFT + 3, y + 3.5F, 7, 0, section.lit ? this.color : 0xFF666C7A);
            Holo.caps(graphics, this.font, section.caption, LEFT + 10, y, 1, 1, false, section.lit ? this.color : 0xFF8A90A0);
            y += 11;
            for (FormattedCharSequence line : this.font.split(Component.literal(section.text.substring(0, Math.min(section.text.length(), letters))), TEXT)) {
                graphics.text(this.font, line, LEFT, y, section.lit ? 0xFFE8ECF4 : 0xFF8A90A0);
                y += 10;
            }
            letters -= section.text.length();
            y += 4;
        }
        // all of them in their own light
        for (int i = 0; i < this.size(); i++) {
            Entry other = this.entry(i);
            float wide = (float) TEXT / this.size();
            Holo.art(graphics, "light", LEFT + wide * (i + 0.5F), 231, wide * 1.4F, 7, 0, Holo.fade(other.color, other.part >= 1 ? 1 : 0.18F));
        }
        graphics.text(this.font, this.summary(), LEFT, 238, 0xFFB8C0D0);
    }

    private void choose(int index, float now) {
        if (index != this.chosen) {
            this.chosen = index;
            this.since = now;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.5F));
        }
    }

    private boolean flip() {
        ArmorSwitch.flip();
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        return true;
    }

    private float angle(int index) {
        return Mth.TWO_PI * index / this.size();
    }

    private float x(int index) {
        return X + RADIUS * Mth.sin(this.angle(index));
    }

    private float y(int index) {
        return Y - RADIUS * Mth.cos(this.angle(index));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.key.matches(event)) {
            this.onClose();
            return true;
        }
        if (event.isSelection()) {
            return this.flip();
        }
        int step = event.isRight() || event.isDown() ? 1 : event.isLeft() || event.isUp() ? -1 : 0;
        if (step != 0) {
            this.choose(Math.floorMod(this.chosen + step, this.size()), this.last);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        return this.over ? this.flip() : super.mouseClicked(event, twice);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
