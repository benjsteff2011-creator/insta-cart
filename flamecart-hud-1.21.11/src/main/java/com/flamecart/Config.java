package com.flamecart;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class Config {
    public static int railDelay = 0, cartDelay = 1, backDelay = 1, corner = 0;
    public static boolean hud = true;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("flamecart.properties");

    public static void load() {
        Properties p = new Properties();
        try (var in = Files.newInputStream(FILE)) {
            p.load(in);
            railDelay = Integer.parseInt(p.getProperty("railDelay", "0"));
            cartDelay = Integer.parseInt(p.getProperty("cartDelay", "1"));
            backDelay = Integer.parseInt(p.getProperty("backDelay", "1"));
            corner = Integer.parseInt(p.getProperty("corner", "0"));
            hud = Boolean.parseBoolean(p.getProperty("hud", "true"));
        } catch (IOException | NumberFormatException ignored) { }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("railDelay", "" + railDelay);
        p.setProperty("cartDelay", "" + cartDelay);
        p.setProperty("backDelay", "" + backDelay);
        p.setProperty("corner", "" + corner);
        p.setProperty("hud", "" + hud);
        try (var out = Files.newOutputStream(FILE)) { p.store(out, "Flame Cart"); }
        catch (IOException ignored) { }
    }
}
