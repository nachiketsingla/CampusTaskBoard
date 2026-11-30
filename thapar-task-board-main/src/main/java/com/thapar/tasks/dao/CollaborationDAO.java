package com.thapar.tasks.dao;

import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.util.DBUtil;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Persists the collaboration layer: private messages, progress and feedback. */
public class CollaborationDAO {
    private String now() { return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString(); }
    public void message(int taskId, int senderId, String body) {
        execute("INSERT INTO task_messages(task_id,sender_id,body,sent_at) VALUES(?,?,?,?)", taskId, senderId, body, 0);
        notifyOtherParticipant(taskId, senderId);
    }
    public void progress(int taskId, int authorId, String note, int value) { execute("INSERT INTO progress_updates(task_id,author_id,note,progress,created_at) VALUES(?,?,?,?,?)", taskId, authorId, note, value); }
    public void review(int taskId, int reviewerId, int rating, String comment) { execute("INSERT INTO reviews(task_id,reviewer_id,rating,comment,created_at) VALUES(?,?,?,?,?)", taskId, reviewerId, comment, rating); }
    private void execute(String sql, int taskId, int userId, String text, int number) {
        try (Connection c=DBUtil.getConnection(); PreparedStatement p=c.prepareStatement(sql)) {
            p.setInt(1,taskId); p.setInt(2,userId);
            if (sql.contains("task_messages")) { p.setString(3,text); p.setString(4,now()); }
            else if (sql.contains("progress_updates")) { p.setString(3,text); p.setInt(4,number); p.setString(5,now()); }
            else { p.setInt(3,number); p.setString(4,text); p.setString(5,now()); }
            p.executeUpdate();
        } catch (SQLException e) { throw new DataAccessException("Could not save collaboration update",e); }
    }
    public List<String> messages(int taskId) { return rows("SELECT u.name, m.body, m.sent_at FROM task_messages m JOIN users u ON m.sender_id=u.id WHERE m.task_id=? ORDER BY m.id",taskId,"%s  ·  %s\n%s"); }
    public List<String> progress(int taskId) { return rows("SELECT u.name, p.note || '  (' || p.progress || '%)', p.created_at FROM progress_updates p JOIN users u ON p.author_id=u.id WHERE p.task_id=? ORDER BY p.id DESC",taskId,"%s  ·  %s\n%s"); }
    public List<String> reviews(int taskId) { return rows("SELECT u.name, r.comment || '  ★' || r.rating || '/5', r.created_at FROM reviews r JOIN users u ON r.reviewer_id=u.id WHERE r.task_id=? ORDER BY r.id DESC",taskId,"%s  ·  %s\n%s"); }
    private List<String> rows(String sql,int id,String format) {
        List<String> out=new ArrayList<>(); try(Connection c=DBUtil.getConnection(); PreparedStatement p=c.prepareStatement(sql)) { p.setInt(1,id); ResultSet r=p.executeQuery(); while(r.next()) out.add(String.format(format,r.getString(1),r.getString(2),r.getString(3))); return out; } catch(SQLException e){throw new DataAccessException("Could not load collaboration updates",e);}
    }

    /** The task poster and accepted helper receive a notification for new chat activity. */
    private void notifyOtherParticipant(int taskId, int senderId) {
        String recipientSql = "SELECT CASE WHEN poster_id = ? THEN assigned_to ELSE poster_id END FROM tasks WHERE id = ?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement recipient = c.prepareStatement(recipientSql)) {
            recipient.setInt(1, senderId);
            recipient.setInt(2, taskId);
            ResultSet rs = recipient.executeQuery();
            if (!rs.next() || rs.getObject(1) == null) return;
            try (PreparedStatement insert = c.prepareStatement(
                    "INSERT INTO notifications(user_id,body,created_at) VALUES(?,?,?)")) {
                insert.setInt(1, rs.getInt(1));
                insert.setString(2, "You have a new message in a task collaboration.");
                insert.setString(3, now());
                insert.executeUpdate();
            }
        } catch (SQLException e) { throw new DataAccessException("Could not notify task collaborator", e); }
    }
}
