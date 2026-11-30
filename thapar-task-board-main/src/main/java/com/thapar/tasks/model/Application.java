package com.thapar.tasks.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** A student's application to a task. */
public class Application {

    public static final String PENDING = "PENDING";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String REJECTED = "REJECTED";

    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("dd MMM, hh:mm a");

    private int id;
    private int taskId;
    private int applicantId;
    private String message;
    private String availability;
    private String status;
    private LocalDateTime appliedAt;

    // filled from JOINs, for display only
    private String applicantName;
    private String applicantEmail;
    private String applicantSkills;
    private String taskTitle;
    private String taskStatus;
    private String posterName;
    private String posterEmail;

    public String getAppliedAtText() {
        return appliedAt == null ? "" : appliedAt.format(SHOW);
    }

    /** Poster's email is only shown to the applicant once they are accepted. */
    public String getContactText() {
        return ACCEPTED.equals(status) ? posterEmail : "-";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getTaskId() { return taskId; }
    public void setTaskId(int taskId) { this.taskId = taskId; }

    public int getApplicantId() { return applicantId; }
    public void setApplicantId(int applicantId) { this.applicantId = applicantId; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }

    public String getApplicantName() { return applicantName; }
    public void setApplicantName(String applicantName) { this.applicantName = applicantName; }

    public String getApplicantEmail() { return applicantEmail; }
    public void setApplicantEmail(String applicantEmail) { this.applicantEmail = applicantEmail; }

    public String getApplicantSkills() { return applicantSkills; }
    public void setApplicantSkills(String applicantSkills) { this.applicantSkills = applicantSkills; }

    public String getTaskTitle() { return taskTitle; }
    public void setTaskTitle(String taskTitle) { this.taskTitle = taskTitle; }

    public String getTaskStatus() { return taskStatus; }
    public void setTaskStatus(String taskStatus) { this.taskStatus = taskStatus; }

    public String getPosterName() { return posterName; }
    public void setPosterName(String posterName) { this.posterName = posterName; }

    public String getPosterEmail() { return posterEmail; }
    public void setPosterEmail(String posterEmail) { this.posterEmail = posterEmail; }
}
