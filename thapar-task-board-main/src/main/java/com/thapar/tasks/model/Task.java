package com.thapar.tasks.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class Task {

    // Task status values
    public static final String OPEN = "OPEN";
    public static final String ASSIGNED = "ASSIGNED";
    public static final String COMPLETED = "COMPLETED";

    public static final List<String> CATEGORIES = List.of(
        "Coding", "Video Editing", "Design", "Arduino / Hardware", "Writing", "Other"
    );

    private int id;
    private int posterId;
    private String posterName;
    private String posterEmail;
    private String title;
    private String description;
    private String category;
    private String pay;
    private LocalDate deadline;
    private String status;
    private Integer assignedTo;      // null until someone is accepted
    private String assignedName;
    private int applicantCount;
    private LocalDateTime createdAt;

    public boolean isExpired() {
        return deadline.isBefore(LocalDate.now());
    }

    /** Text for the "Days left" column. */
    public String getDaysLeftText() {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), deadline);
        if (days < 0) return "Expired";
        if (days == 0) return "Today";
        return Math.max(days, 1) + (days == 1 ? " day" : " days");
    }

    /** True if any of the user's skills appears in the title, description or category. */
    public boolean matchesSkills(Set<String> skills) {
        String text = (title + " " + description + " " + category).toLowerCase();
        for (String skill : skills) {
            if (text.contains(skill)) {
                return true;
            }
        }
        return false;
    }

    public String getAssignedText() {
        return assignedName == null ? "-" : assignedName;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPosterId() { return posterId; }
    public void setPosterId(int posterId) { this.posterId = posterId; }

    public String getPosterName() { return posterName; }
    public void setPosterName(String posterName) { this.posterName = posterName; }

    public String getPosterEmail() { return posterEmail; }
    public void setPosterEmail(String posterEmail) { this.posterEmail = posterEmail; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getPay() { return pay; }
    public void setPay(String pay) { this.pay = pay; }

    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Integer assignedTo) { this.assignedTo = assignedTo; }

    public String getAssignedName() { return assignedName; }
    public void setAssignedName(String assignedName) { this.assignedName = assignedName; }

    public int getApplicantCount() { return applicantCount; }
    public void setApplicantCount(int applicantCount) { this.applicantCount = applicantCount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Task)) return false;
        return id == ((Task) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // Used by ListView ("Recently viewed")
    @Override
    public String toString() {
        return title;
    }
}
