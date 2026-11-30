package com.thapar.tasks.dao;

import com.thapar.tasks.model.Application;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

public class ApplicationDAO extends BaseDAO<Application> {

    private static final String SELECT =
        "SELECT a.*, u.name AS applicant_name, u.email AS applicant_email, u.skills AS applicant_skills, " +
        "  t.title AS task_title, t.status AS task_status, p.name AS poster_name, p.email AS poster_email " +
        "FROM applications a " +
        "JOIN users u ON a.applicant_id = u.id " +
        "JOIN tasks t ON a.task_id = t.id " +
        "JOIN users p ON t.poster_id = p.id ";

    @Override
    protected Application mapRow(ResultSet rs) throws SQLException {
        Application a = new Application();
        a.setId(rs.getInt("id"));
        a.setTaskId(rs.getInt("task_id"));
        a.setApplicantId(rs.getInt("applicant_id"));
        a.setMessage(rs.getString("message"));
        a.setAvailability(rs.getString("availability"));
        a.setStatus(rs.getString("status"));
        a.setAppliedAt(LocalDateTime.parse(rs.getString("applied_at")));
        a.setApplicantName(rs.getString("applicant_name"));
        a.setApplicantEmail(rs.getString("applicant_email"));
        a.setApplicantSkills(rs.getString("applicant_skills"));
        a.setTaskTitle(rs.getString("task_title"));
        a.setTaskStatus(rs.getString("task_status"));
        a.setPosterName(rs.getString("poster_name"));
        a.setPosterEmail(rs.getString("poster_email"));
        return a;
    }

    @Override
    public Optional<Application> findById(int id) {
        return findOne(SELECT + "WHERE a.id = ?", id, -1);
    }

    /** The given student's application to a task, if they applied. */
    public Optional<Application> findMine(int taskId, int applicantId) {
        return findOne(SELECT + "WHERE a.task_id = ? AND a.applicant_id = ?", taskId, applicantId);
    }

    private Optional<Application> findOne(String sql, int first, int second) {
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, first);
            if (second != -1) {
                ps.setInt(2, second);
            }
            List<Application> list = mapAll(ps.executeQuery());
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        } catch (SQLException e) {
            throw fail("load application", e);
        }
    }

    public void apply(int taskId, int applicantId, String message, String availability) {
        String sql = "INSERT INTO applications (task_id, applicant_id, message, availability, applied_at) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, taskId);
            ps.setInt(2, applicantId);
            ps.setString(3, message);
            ps.setString(4, availability);
            ps.setString(5, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
            ps.executeUpdate();
            try (PreparedStatement notify = con.prepareStatement(
                    "INSERT INTO notifications(user_id, body, created_at) SELECT poster_id, ?, ? FROM tasks WHERE id = ?")) {
                notify.setString(1, "New application received for your task.");
                notify.setString(2, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
                notify.setInt(3, taskId);
                notify.executeUpdate();
            }
            LOG.info("User " + applicantId + " applied to task " + taskId);
        } catch (SQLException e) {
            throw fail("apply", e);
        }
    }

    /** Applicants for one task (seen by the poster). */
    public List<Application> findByTask(int taskId) {
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE a.task_id = ? ORDER BY a.applied_at, a.id")) {
            ps.setInt(1, taskId);
            return mapAll(ps.executeQuery());
        } catch (SQLException e) {
            throw fail("load applicants", e);
        }
    }

    /** Everything one student has applied to. */
    public List<Application> findByApplicant(int applicantId) {
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE a.applicant_id = ? ORDER BY a.applied_at DESC, a.id DESC")) {
            ps.setInt(1, applicantId);
            return mapAll(ps.executeQuery());
        } catch (SQLException e) {
            throw fail("load your applications", e);
        }
    }

    /*
     * Accepting an applicant changes three things together, so it is ONE transaction:
     *   1. chosen application -> ACCEPTED
     *   2. other applications -> REJECTED
     *   3. task               -> ASSIGNED to that student
     * If anything fails, rollback() undoes all of it.
     * Returns false if the task isn't the poster's or is no longer OPEN.
     */
    public boolean accept(int applicationId, int posterId) {
        Connection con = null;
        try {
            con = connect();
            con.setAutoCommit(false);

            PreparedStatement check = con.prepareStatement(
                "SELECT a.task_id, a.applicant_id FROM applications a JOIN tasks t ON a.task_id = t.id " +
                "WHERE a.id = ? AND t.poster_id = ? AND t.status = 'OPEN'");
            check.setInt(1, applicationId);
            check.setInt(2, posterId);
            ResultSet rs = check.executeQuery();
            if (!rs.next()) {
                con.rollback();
                return false;
            }
            int taskId = rs.getInt("task_id");
            int applicantId = rs.getInt("applicant_id");

            PreparedStatement accept = con.prepareStatement(
                "UPDATE applications SET status = 'ACCEPTED' WHERE id = ?");
            accept.setInt(1, applicationId);
            accept.executeUpdate();

            PreparedStatement reject = con.prepareStatement(
                "UPDATE applications SET status = 'REJECTED' WHERE task_id = ? AND id <> ?");
            reject.setInt(1, taskId);
            reject.setInt(2, applicationId);
            reject.executeUpdate();

            PreparedStatement assign = con.prepareStatement(
                "UPDATE tasks SET status = 'ASSIGNED', assigned_to = ? WHERE id = ?");
            assign.setInt(1, applicantId);
            assign.setInt(2, taskId);
            assign.executeUpdate();

            PreparedStatement notify = con.prepareStatement(
                "INSERT INTO notifications(user_id, body, created_at) VALUES (?, ?, ?)");
            notify.setInt(1, applicantId);
            notify.setString(2, "Great news — your application was accepted. You can now chat and share progress.");
            notify.setString(3, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
            notify.executeUpdate();

            con.commit();
            LOG.info("Application " + applicationId + " accepted for task " + taskId);
            return true;
        } catch (SQLException e) {
            rollback(con);
            throw fail("accept applicant", e);
        } finally {
            close(con);
        }
    }

    /** DELETE: a student can withdraw only while still PENDING. */
    public boolean withdraw(int applicationId, int applicantId) {
        String sql = "DELETE FROM applications WHERE id = ? AND applicant_id = ? AND status = 'PENDING'";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, applicationId);
            ps.setInt(2, applicantId);
            boolean done = ps.executeUpdate() == 1;
            if (done) LOG.info("Application " + applicationId + " withdrawn");
            return done;
        } catch (SQLException e) {
            throw fail("withdraw application", e);
        }
    }
}
