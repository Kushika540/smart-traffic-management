package com.smarttraffic.config;

import java.io.*;
import java.util.Properties;

/** Loads and saves config.properties (File Handling - Module III). */
public final class AppConfig {
    private static final File FILE = new File("config.properties");
    private static final Properties props = new Properties();

    static { load(); }

    private AppConfig() {}

    public static void load() {
        try (InputStream in = new FileInputStream(FILE)) {
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("config.properties not found in " + FILE.getAbsolutePath(), e);
        }
    }

    public static void save() {
        try (OutputStream out = new FileOutputStream(FILE)) {
            props.store(out, "Smart Traffic configuration");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String get(String key) { return props.getProperty(key, ""); }
    public static int getInt(String key) { return Integer.parseInt(get(key).trim()); }
    public static double getDouble(String key) { return Double.parseDouble(get(key).trim()); }
    public static void set(String key, Object value) { props.setProperty(key, String.valueOf(value)); }
}
