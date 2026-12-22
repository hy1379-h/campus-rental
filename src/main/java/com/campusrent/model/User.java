package com.campusrent.model;

public class User {

    private final long id;
    private final String username;
    private final String realName;
    private final String studentNo;
    private final String role;
    private final int creditScore;
    private final String createdAt;

    public User(long id, String username, String realName, String studentNo, String role,
                int creditScore, String createdAt) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.studentNo = studentNo;
        this.role = role;
        this.creditScore = creditScore;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getRealName() {
        return realName;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public String getRole() {
        return role;
    }

    public int getCreditScore() {
        return creditScore;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public String getInitial() {
        return realName == null || realName.isEmpty() ? "?" : realName.substring(0, 1);
    }

    public String getCreditLevel() {
        return com.campusrent.util.Dicts.creditLevel(creditScore);
    }
}
