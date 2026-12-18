package org.cheeseboard.table;

/** What a browser sends when someone types in the chat box. (Who sent it comes from the login.) */
public record ChatIn(String text) {}
