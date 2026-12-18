package org.cheeseboard.dice;

/** Something that can roll one die. Real games use SecureDie; tests use a fake. */
@FunctionalInterface
public interface Die {
    /** Returns a number from 1 to sides. */
    int roll(int sides);
}
