package com.thapar.tasks.model;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A registered student.
 * Serializable so the logged-in user can be saved to a file for "Remember me".
 */
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String name;
    private String email;
    private String skills;   // comma separated, e.g. "java, video editing"

    public User() { }

    public User(int id, String name, String email, String skills) {
        this.id = id;
        this.name = Objects.requireNonNull(name);
        this.email = Objects.requireNonNull(email);
        this.skills = skills;
    }

    /** Skills as a set of lowercase words, e.g. {"java", "video editing"}. */
    public Set<String> getSkillSet() {
        Set<String> set = new HashSet<>();
        if (skills == null) {
            return set;
        }
        for (String s : skills.split(",")) {
            String clean = s.trim().toLowerCase();
            if (!clean.isEmpty()) {
                set.add(clean);
            }
        }
        return set;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        return id == ((User) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name + " <" + email + ">";
    }
}
