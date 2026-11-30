package com.thapar.tasks.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Reads app.properties (configuration file). All members are static: one config for the whole app. */
public final class Config {

    private static final Properties props = new Properties();

    private Config() { }   // no objects of this class

    public static void load() {
        // 1. defaults packed inside the app (src/main/resources/app.properties)
        try (InputStream in = Config.class.getResourceAsStream("/app.properties")) {
            if (in == null) {
                throw new IllegalStateException("app.properties not found");
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read app.properties", e);
        }

        // 2. optional override file in the folder you run the app from
        File local = new File("app.properties");
        if (local.exists()) {
            try (InputStream in = new FileInputStream(local)) {
                props.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Could not read " + local.getAbsolutePath(), e);
            }
        }
    }

    public static String get(String key) {
        return props.getProperty(key);
    }

    public static boolean getBoolean(String key) {
        return Boolean.parseBoolean(props.getProperty(key, "false"));
    }
}
