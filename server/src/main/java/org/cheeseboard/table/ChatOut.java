package org.cheeseboard.table;

import java.time.Instant;

import org.cheeseboard.dice.DiceResult;

/**
 * What the server sends to the browser.
 * kind is "chat", "roll" or "system"; roll is only filled in for rolls.
 * id is null for messages that were never saved (like error notes).
 */
public record ChatOut(Long id, String kind, String name, String text, DiceResult roll, Instant at) {

    public static ChatOut system(String text) {
        return new ChatOut(null, "system", null, text, null, Instant.now());
    }
}
