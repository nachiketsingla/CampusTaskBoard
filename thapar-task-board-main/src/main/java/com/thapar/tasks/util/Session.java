package com.thapar.tasks.util;

import com.thapar.tasks.model.Task;
import com.thapar.tasks.model.User;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

/** Who is logged in right now, plus the "Recently viewed" tasks (static: one per app run). */
public final class Session {

    private static final int MAX_RECENT = 5;

    private static User currentUser;
    private static final LinkedList<Task> recent = new LinkedList<>();

    private Session() { }

    public static void login(User user) {
        currentUser = user;
        recent.clear();
    }

    public static void logout() {
        currentUser = null;
        recent.clear();
    }

    public static User getUser() {
        return currentUser;
    }

    /** Newest goes to the front; same task is never listed twice; only 5 kept. */
    public static void addRecent(Task task) {
        removeRecent(task.getId());
        recent.addFirst(task);
        if (recent.size() > MAX_RECENT) {
            recent.removeLast();
        }
    }

    public static void removeRecent(int taskId) {
        Iterator<Task> it = recent.iterator();
        while (it.hasNext()) {
            if (it.next().getId() == taskId) {
                it.remove();
            }
        }
    }

    public static List<Task> getRecent() {
        return new ArrayList<>(recent);
    }
}
