package com.serverspawn;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

public final class ServerSpawnConfig {
    private static final String CONFIG_DIR_NAME = "config";
    private static final String CONFIG_FILE_NAME = "serverspawn.properties";

    private static final ServerSpawnConfig INSTANCE = new ServerSpawnConfig();

    private File serverRootDir;
    private boolean enabled = false;
    private double x = 0.0;
    private double y = 64.0;
    private double z = 0.0;
    private float yaw = 0.0F;
    private float pitch = 0.0F;
    private boolean overrideBed = false;

    private ServerSpawnConfig() {
    }

    public static ServerSpawnConfig getInstance() {
        return INSTANCE;
    }

    public synchronized File getConfigFile() {
        File baseDir = (this.serverRootDir != null) ? this.serverRootDir : new File(".");
        return new File(new File(baseDir, CONFIG_DIR_NAME), CONFIG_FILE_NAME);
    }

    public synchronized void load(File rootDir) {
        if (rootDir != null) {
            this.serverRootDir = rootDir;
        }

        File file = getConfigFile();
        if (!file.exists()) {
            save();
            return;
        }

        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            props.load(in);
            this.enabled = Boolean.parseBoolean(props.getProperty("enabled", "false").trim());
            this.x = parseDouble(props.getProperty("x"), 0.0);
            this.y = parseDouble(props.getProperty("y"), 64.0);
            this.z = parseDouble(props.getProperty("z"), 0.0);
            this.yaw = parseFloat(props.getProperty("yaw"), 0.0F);
            this.pitch = parseFloat(props.getProperty("pitch"), 0.0F);
            this.overrideBed = Boolean.parseBoolean(props.getProperty("override-bed", "false").trim());
        } catch (IOException e) {
            System.err.println("[ServerSpawn] Failed to read " + file.getPath() + ": " + e.getMessage());
        }
    }

    public synchronized void setSpawn(double x, double y, double z, float yaw, float pitch) {
        this.enabled = true;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        save();
    }

    public synchronized void save() {
        File file = getConfigFile();
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            System.err.println("[ServerSpawn] Failed to create config directory: " + parent.getPath());
            return;
        }

        String content = "# ServerSpawn configuration for BTW CE 3.1.1 (Server-Side Only)\n"
                + "# Set override-bed=true to force all players to respawn at server spawn even with a valid bed/beacon.\n"
                + "enabled=" + this.enabled + "\n"
                + "x=" + String.format(Locale.ROOT, "%.4f", this.x) + "\n"
                + "y=" + String.format(Locale.ROOT, "%.4f", this.y) + "\n"
                + "z=" + String.format(Locale.ROOT, "%.4f", this.z) + "\n"
                + "yaw=" + String.format(Locale.ROOT, "%.2f", this.yaw) + "\n"
                + "pitch=" + String.format(Locale.ROOT, "%.2f", this.pitch) + "\n"
                + "override-bed=" + this.overrideBed + "\n";

        try (FileOutputStream fos = new FileOutputStream(file);
             Writer writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
            writer.write(content);
            writer.flush();
            fos.flush();
            fos.getFD().sync();
        } catch (IOException e) {
            System.err.println("[ServerSpawn] Failed to write " + file.getPath() + ": " + e.getMessage());
        }
    }

    public synchronized boolean isEnabled() {
        return this.enabled;
    }

    public synchronized double getX() {
        return this.x;
    }

    public synchronized double getY() {
        return this.y;
    }

    public synchronized double getZ() {
        return this.z;
    }

    public synchronized float getYaw() {
        return this.yaw;
    }

    public synchronized float getPitch() {
        return this.pitch;
    }

    public synchronized boolean isOverrideBed() {
        return this.overrideBed;
    }

    private static double parseDouble(String raw, double fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            double val = Double.parseDouble(raw.trim());
            return Double.isFinite(val) ? val : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float parseFloat(String raw, float fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            float val = Float.parseFloat(raw.trim());
            return Float.isFinite(val) ? val : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
