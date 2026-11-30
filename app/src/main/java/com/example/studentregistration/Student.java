package com.example.studentregistration;

public class Student {
    private int id;
    private String name;
    private String regNumber;
    private String email;
    private String gender;
    private String programme;
    private String studyMode;
    private boolean notificationsEnabled;

    public Student(int id, String name, String regNumber, String email, String gender, String programme, String studyMode, boolean notificationsEnabled) {
        this.id = id;
        this.name = name;
        this.regNumber = regNumber;
        this.email = email;
        this.gender = gender;
        this.programme = programme;
        this.studyMode = studyMode;
        this.notificationsEnabled = notificationsEnabled;
    }

    public Student(String name, String regNumber, String email, String gender, String programme, String studyMode, boolean notificationsEnabled) {
        this(-1, name, regNumber, email, gender, programme, studyMode, notificationsEnabled);
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getRegNumber() { return regNumber; }
    public String getEmail() { return email; }
    public String getGender() { return gender; }
    public String getProgramme() { return programme; }
    public String getStudyMode() { return studyMode; }
    public boolean isNotificationsEnabled() { return notificationsEnabled; }
}
