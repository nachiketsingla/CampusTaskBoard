package com.thapar.tasks.util;

import com.thapar.tasks.model.User;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * "Remember me": the logged-in User object is serialized to a file,
 * and deserialized the next time the app starts.
 */
public final class SessionStore {

    private static final Logger LOG = AppLogger.get();

    private SessionStore() { }

    private static File file() {
        return new File(Config.get("session.file"));
    }

    public static void save(User user) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file()))) {
            out.writeObject(user);
            LOG.info("Saved session for " + user.getEmail());
        } catch (IOException e) {
            LOG.warning("Could not save session: " + e.getMessage());
        }
    }

    public static Optional<User> load() {
        File f = file();
        if (!f.exists()) {
            return Optional.empty();
        }
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(f))) {
            User user = (User) in.readObject();
            return Optional.of(user);
        } catch (IOException | ClassNotFoundException e) {
            LOG.warning("Saved session is unreadable, ignoring it: " + e.getMessage());
            clear();
            return Optional.empty();
        }
    }

    public static void clear() {
        File f = file();
        if (f.exists() && !f.delete()) {
            LOG.warning("Could not delete " + f.getAbsolutePath());
        }
    }
}
