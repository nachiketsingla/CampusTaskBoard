package com.thapar.tasks.util;

import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** One shared java.util.logging Logger that writes to the console and to logs/app.log. */
public final class AppLogger {

    private static final Logger LOG = Logger.getLogger("CampusTasks");
    private static boolean ready = false;

    private AppLogger() { }

    public static synchronized void setup() {
        if (ready) {
            return;
        }
        String path = Config.get("log.file");
        try {
            File file = new File(path);
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            FileHandler handler = new FileHandler(path, true);   // true = append
            handler.setFormatter(new SimpleFormatter());
            LOG.addHandler(handler);
            ready = true;
        } catch (IOException e) {
            LOG.warning("Could not open log file " + path + ": " + e.getMessage());
        }
    }

    public static Logger get() {
        return LOG;
    }
}
