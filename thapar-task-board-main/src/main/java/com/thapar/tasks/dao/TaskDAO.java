package com.thapar.tasks.dao;

import com.thapar.tasks.model.Task;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

public class TaskDAO extends BaseDAO<Task> {

    // One SELECT used by every query, so mapRow always sees the same columns
    private static final String SELECT =
        "SELECT t.*, p.name AS poster_name, p.email AS poster_email, a.name AS assigned_name, " +
        "  (SELECT COUNT(*) FROM applications ap WHERE ap.task_id = t.id) AS applicant_count " +
        "FROM tasks t " +
        "JOIN users p ON t.poster_id = p.id " +
        "LEFT JOIN users a ON t.assigned_to = a.id ";

    @Override
    protected Task mapRow(ResultSet rs) throws SQLException {
        Task t = new Task();
        t.setId(rs.getInt("id"));
        t.setPosterId(rs.getInt("poster_id"));
        t.setPosterName(rs.getString("poster_name"));
        t.setPosterEmail(rs.getString("poster_email"));
        t.setTitle(rs.getString("title"));
        t.setDescription(rs.getString("description"));
        t.setCategory(rs.getString("category"));
        t.setPay(rs.getString("pay"));
        t.setDeadline(LocalDate.parse(rs.getString("deadline")));
        t.setStatus(rs.getString("status"));
        int assigned = rs.getInt("assigned_to");
        if (!rs.wasNull()) {
            t.setAssignedTo(assigned);
        }
        t.setAssignedName(rs.getString("assigned_name"));
        t.setApplicantCount(rs.getInt("applicant_count"));
        t.setCreatedAt(LocalDateTime.parse(rs.getString("created_at")));
        return t;
    }

    @Override
    public Optional<Task> findById(int id) {
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE t.id = ?")) {
            ps.setInt(1, id);
            List<Task> list = mapAll(ps.executeQuery());
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        } catch (SQLException e) {
            throw fail("load task", e);
        }
    }

    /** INSERT a new OPEN task. */
    public void create(Task t) {
        String sql = "INSERT INTO tasks (poster_id, title, description, category, pay, deadline, created_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, t.getPosterId());
            ps.setString(2, t.getTitle());
            ps.setString(3, t.getDescription());
            ps.setString(4, t.getCategory());
            ps.setString(5, t.getPay());
            ps.setString(6, t.getDeadline().toString());
            ps.setString(7, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
            ps.executeUpdate();
            LOG.info("Task posted: " + t.getTitle());
        } catch (SQLException e) {
            throw fail("post task", e);
        }
    }

    /** All OPEN tasks (filtering and sorting is done in Java on the browse page). */
    public List<Task> findOpen() {
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE t.status = 'OPEN' ORDER BY t.created_at DESC, t.id DESC")) {
            return mapAll(ps.executeQuery());
        } catch (SQLException e) {
            throw fail("load tasks", e);
        }
    }

    public List<Task> findByPoster(int posterId) {
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE t.poster_id = ? ORDER BY t.created_at DESC, t.id DESC")) {
            ps.setInt(1, posterId);
            return mapAll(ps.executeQuery());
        } catch (SQLException e) {
            throw fail("load your tasks", e);
        }
    }

    /** Tasks where this user is one of the two active collaborators. */
    public List<Task> findCollaborationsForUser(int userId) {
        String sql = SELECT + "WHERE (t.poster_id = ? OR t.assigned_to = ?) " +
                     "AND t.assigned_to IS NOT NULL ORDER BY t.created_at DESC, t.id DESC";
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            return mapAll(ps.executeQuery());
        } catch (SQLException e) {
            throw fail("load conversations", e);
        }
    }

    /** UPDATE: only the poster can complete, and only an ASSIGNED task. */
    public boolean markCompleted(int taskId, int posterId) {
        String sql = "UPDATE tasks SET status = 'COMPLETED' WHERE id = ? AND poster_id = ? AND status = 'ASSIGNED'";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, taskId);
            ps.setInt(2, posterId);
            boolean done = ps.executeUpdate() == 1;
            if (done) {
                try (PreparedStatement notify = con.prepareStatement(
                        "INSERT INTO notifications(user_id, body, created_at) SELECT assigned_to, ?, ? FROM tasks WHERE id = ?")) {
                    notify.setString(1, "Your task was marked complete. Leave a review for the collaboration.");
                    notify.setString(2, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
                    notify.setInt(3, taskId);
                    notify.executeUpdate();
                }
                LOG.info("Task " + taskId + " completed");
            }
            return done;
        } catch (SQLException e) {
            throw fail("complete task", e);
        }
    }

    /**
     * DELETE an OPEN task and its applications.
     * Two DELETEs must both happen or neither, so this is one transaction.
     */
    public boolean delete(int taskId, int posterId) {
        Connection con = null;
        try {
            con = connect();
            con.setAutoCommit(false);

            PreparedStatement check = con.prepareStatement(
                "SELECT 1 FROM tasks WHERE id = ? AND poster_id = ? AND status = 'OPEN'");
            check.setInt(1, taskId);
            check.setInt(2, posterId);
            if (!check.executeQuery().next()) {
                con.rollback();
                return false;
            }

            PreparedStatement delApps = con.prepareStatement("DELETE FROM applications WHERE task_id = ?");
            delApps.setInt(1, taskId);
            delApps.executeUpdate();

            PreparedStatement delTask = con.prepareStatement("DELETE FROM tasks WHERE id = ?");
            delTask.setInt(1, taskId);
            delTask.executeUpdate();

            con.commit();
            LOG.info("Task " + taskId + " deleted");
            return true;
        } catch (SQLException e) {
            rollback(con);
            throw fail("delete task", e);
        } finally {
            close(con);
        }
    }
}
