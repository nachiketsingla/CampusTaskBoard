package com.thapar.tasks.util;

import com.thapar.tasks.dao.ApplicationDAO;
import com.thapar.tasks.dao.TaskDAO;
import com.thapar.tasks.dao.UserDAO;
import com.thapar.tasks.model.Task;

import java.time.LocalDate;

/** Adds a few users and tasks on the very first run so the app isn't empty in a demo. */
public final class DemoData {

    private DemoData() { }

    public static void seedIfEmpty() {
        UserDAO users = new UserDAO();
        if (users.count() > 0) {
            return;
        }
        TaskDAO tasks = new TaskDAO();
        ApplicationDAO apps = new ApplicationDAO();

        int aarav = users.register("Aarav Sharma", "aarav@thapar.edu", "demo123", "video editing, premiere pro, photography");
        int riya = users.register("Riya Kapoor", "riya@thapar.edu", "demo123", "java, python, arduino");
        int kabir = users.register("Kabir Singh", "kabir@thapar.edu", "demo123", "design, figma, canva");

        tasks.create(task(riya, "Edit a 2-minute fest promo video",
            "Need someone to cut and colour-grade raw clips from our society fest into a short promo. Clips are ready on Drive.",
            "Video Editing", "₹500", 6));
        tasks.create(task(aarav, "Fix my Arduino line-follower robot",
            "IR sensors are wired but the robot keeps turning left. Need help debugging the code and wiring before the lab demo.",
            "Arduino / Hardware", "₹300", 3));
        tasks.create(task(aarav, "Design a poster for a coding contest",
            "A4 poster plus an Instagram post for our club's coding contest. Club logo will be shared.",
            "Design", "Free / favour", 5));
        tasks.create(task(kabir, "Explain Java JDBC transactions before my viva",
            "One hour session to go through commit, rollback and PreparedStatement with examples.",
            "Coding", "₹200", 2));
        tasks.create(task(riya, "Proofread my internship SOP",
            "About 800 words. Grammar and flow check, comments in Google Docs.",
            "Writing", "₹150", 4));

        // Kabir applies to Riya's video task, so the "applicants" screen has something in it
        apps.apply(1, kabir, "I edit reels for my hostel's page and can turn this around in 2 days.", "Evenings after 6 pm");

        AppLogger.get().info("Demo data added (password for all demo users: demo123)");
    }

    private static Task task(int posterId, String title, String desc, String category, String pay, int daysFromNow) {
        Task t = new Task();
        t.setPosterId(posterId);
        t.setTitle(title);
        t.setDescription(desc);
        t.setCategory(category);
        t.setPay(pay);
        t.setDeadline(LocalDate.now().plusDays(daysFromNow));
        return t;
    }
}
