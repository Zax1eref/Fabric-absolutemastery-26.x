package net.anas.absolutemastery.client;

import net.anas.absolutemastery.AbsoluteMastery;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Whether the armor is drawn on this screen. An empty file in the config folder stands for hidden. */
final class ArmorSwitch {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(AbsoluteMastery.id("hidden").toDebugFileName());
    private static boolean hidden = Files.exists(FILE);

    static boolean hidden() {
        return hidden;
    }

    static void flip() {
        hidden = !hidden;
        try {
            if (hidden) {
                Files.write(FILE, new byte[0]);
            } else {
                Files.deleteIfExists(FILE);
            }
        } catch (IOException e) {
            LoggerFactory.getLogger(ArmorSwitch.class).warn("Whether the armor is hidden is only remembered until the game is closed", e);
        }
    }
}
