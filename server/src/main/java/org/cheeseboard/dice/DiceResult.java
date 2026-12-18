package org.cheeseboard.dice;

/** What one roll produced, e.g. ("2d6+1", 9, "2d6 [3, 5] + 1"). */
public record DiceResult(String expression, int total, String breakdown) {}
