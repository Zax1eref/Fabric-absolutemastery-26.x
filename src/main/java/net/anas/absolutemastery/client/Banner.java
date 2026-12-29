package net.anas.absolutemastery.client;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ObjectShare;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

/** Opens across the upper part of the screen when something has been reached. */
final class Banner {
    private static final float OPEN = 10, LAST = 75;
    /** The Absolute Mastery and The Absolute Defending wait for each other. */
    private static final String BUSY = "absolute:banner";

    private record News(String icon, String title, String text, int color) {
    }

    private final Queue<News> queue = new ArrayDeque<>();
    private float since = -1;

    void add(String icon, String title, String text, int color) {
        this.queue.add(new News(icon, title, text, color));
    }

    void clear() {
        this.queue.clear();
        this.since = -1;
    }

    void draw(GuiGraphicsExtractor graphics, Font font, float now) {
        News news = this.queue.peek();
        if (news == null) {
            return;
        }
        if (this.since < 0) {
            ObjectShare share = FabricLoader.getInstance().getObjectShare();
            if (share.get(BUSY) instanceof Long until && Util.getMillis() < until) {
                return;
            }
            share.put(BUSY, Util.getMillis() + (long) (LAST * 50));
            this.since = now;
        }
        float age = now - this.since;
        if (age > LAST) {
            this.queue.remove();
            this.since = -1;
            return;
        }
        float x = graphics.guiWidth() / 2F, y = graphics.guiHeight() * 0.16F;
        float shown = Math.min(Holo.ease(age / OPEN), Holo.ease((LAST - age) / OPEN));
        float text = Mth.clamp((age - 5) / 8, 0, 1) * Mth.clamp((LAST - age) / 6, 0, 1);
        float burst = Holo.ease(age / 25);
        List<FormattedCharSequence> lines = font.split(Component.literal(news.text), Math.min(300, graphics.guiWidth() - 40));
        float high = 40 + 10 * lines.size();
        float top = y + 24, middle = top + high / 2;

        Holo.art(graphics, "edges", x, graphics.guiHeight() / 2F, graphics.guiWidth(), graphics.guiHeight(), 0, Holo.fade(news.color, 0.6F * (1 - burst)));
        Holo.art(graphics, "band", x, middle, 420, high * shown, 0, Holo.fade(Holo.DARK, shown));
        Holo.art(graphics, "beam", x, middle - high / 2 * shown, 420 * shown, 9, 0, Holo.fade(news.color, shown));
        Holo.art(graphics, "beam", x, middle + high / 2 * shown, 420 * shown, 9, 0, Holo.fade(news.color, shown));
        Holo.art(graphics, "rays", x, y, 60 + 110 * burst, now * 0.012F, Holo.fade(Holo.bright(news.color, 0.3F), 0.75F * shown));
        Holo.art(graphics, "ring", x, y, 140 - 62 * burst, now * -0.02F, Holo.fade(news.color, shown));
        Holo.medallion(graphics, news.icon, x, y, 40 * shown, 1, news.color, 1 - 0.6F * burst, shown, now);
        // the letters come together
        Holo.caps(graphics, font, news.title, x, top + 15, 2, 1 + 8 * (1 - Holo.ease((age - 3) / 14)), true, Holo.fade(Holo.bright(news.color, 0.35F), text));
        if (text > 0.05F) {
            for (int i = 0; i < lines.size(); i++) {
                graphics.text(font, lines.get(i), (int) x - font.width(lines.get(i)) / 2, (int) top + 37 + 10 * i, Holo.fade(-1, text));
            }
        }
    }
}
