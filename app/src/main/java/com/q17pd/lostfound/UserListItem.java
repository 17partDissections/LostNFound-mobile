package com.q17pd.lostfound;

public class UserListItem {
    private int id;
    private String name;
    private String surname;

    public int getId() { return id; }

    public String getFullName() {
        String n = name == null ? "" : name;
        String s = surname == null ? "" : surname;
        return (n + " " + s).trim();
    }
}