package com.niferx.blackfreezer;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/**
 * Installs the Black Freezer form into DragonMineZ's config before that mod reads it.
 * DragonMineZ picks up any extra JSON in config/dragonminez/races/frostdemon/forms.
 */
@Mod(BlackFreezerMod.MOD_ID)
public class BlackFreezerMod {
    public static final String MOD_ID = "blackfreezer";
    /** Bump when the shipped form JSON changes. A newer marker rewrites the config files. */
    public static final String FORM_VERSION = "4";

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String[] FORM_FILES = {"goldenfreezer.json", "goldencooler.json", "blackfreezer.json", "blackcooler.json"};

    public BlackFreezerMod() {
        if (installForm()) {
            reloadDragonMineZIfAlreadyLoaded();
        }
    }

    /**
     * @return true when the form file was written on this launch
     */
    private static boolean installForm() {
        Path formsDir = FMLPaths.CONFIGDIR.get()
                .resolve("dragonminez")
                .resolve("races")
                .resolve("frostdemon")
                .resolve("forms");
        Path marker = formsDir.resolve("blackfreezer.addon.version");

        try {
            Files.createDirectories(formsDir);
            String installed = Files.exists(marker)
                    ? Files.readString(marker, StandardCharsets.UTF_8).trim()
                    : "";
            boolean complete = FORM_VERSION.equals(installed);
            if (complete) {
                for (String name : FORM_FILES) {
                    if (!Files.exists(formsDir.resolve(name))) {
                        complete = false;
                        break;
                    }
                }
            }
            if (complete) {
                LOGGER.info("Freezer forms already installed ({})", formsDir);
                return false;
            }

            for (String name : FORM_FILES) {
                String resource = "/data/blackfreezer/forms/" + name;
                try (InputStream in = BlackFreezerMod.class.getResourceAsStream(resource)) {
                    if (in == null) {
                        throw new IOException("Bundled form resource missing: " + resource);
                    }
                    Files.copy(in, formsDir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            Files.writeString(marker, FORM_VERSION, StandardCharsets.UTF_8);
            LOGGER.info("Installed Golden Freezer, Golden Cooler, Black Freezer and Black Cooler at {}", formsDir);
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to install the Black Freezer form", e);
            return false;
        }
    }

    /**
     * DragonMineZ reads form JSON inside its own constructor. If that already happened,
     * reload so the new file is picked up on this same launch.
     */
    @SuppressWarnings("unchecked")
    private static void reloadDragonMineZIfAlreadyLoaded() {
        try {
            Class<?> manager = Class.forName("com.dragonminez.common.config.ConfigManager");
            Object forms = manager.getMethod("getAllForms").invoke(null);
            if (!(forms instanceof Map<?, ?> loaded) || !loaded.containsKey("frostdemon")) {
                return;
            }
            Method reload = manager.getMethod("reload");
            reload.invoke(null);
            LOGGER.info("Reloaded DragonMineZ configs so Black Freezer is active this launch");
        } catch (ClassNotFoundException e) {
            LOGGER.warn("DragonMineZ is not loaded; the Black Freezer form file was written but not activated");
        } catch (ReflectiveOperationException e) {
            LOGGER.error("Could not reload DragonMineZ configs after installing Black Freezer", e);
        }
    }
}
