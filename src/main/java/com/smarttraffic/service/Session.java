package com.smarttraffic.service;

/** The user logged in to the desktop app. */
public final class Session {
    public record User(int id, String username, String fullName, String role) {}

    private static User current;

    private Session() {}

    public static User get() { return current; }
    public static void set(User u) { current = u; }
    public static String username() { return current == null ? "system" : current.username(); }
    public static boolean hasRole(String... roles) {
        if (current == null) return false;
        for (String r : roles) if (r.equals(current.role())) return true;
        return false;
    }
}
