package org.cheeseboard.dice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayDeque;
import java.util.List;

import org.junit.jupiter.api.Test;

class DiceRollerTest {

    /** A pretend die that returns the numbers we list, in order. */
    private static DiceRoller rollerReturning(Integer... values) {
        ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(values));
        return new DiceRoller(sides -> queue.removeFirst());
    }

    @Test
    void addsDiceAndNumbers() {
        DiceResult r = rollerReturning(3, 5).roll("2d6 + 1");
        assertEquals(9, r.total());
        assertEquals("2d6 [3, 5] + 1", r.breakdown());
    }

    @Test
    void singleDieWithoutCount() {
        assertEquals(17, rollerReturning(17).roll("d20").total());
    }

    @Test
    void subtracts() {
        assertEquals(2, rollerReturning(6).roll("d6-4").total());
    }

    @Test
    void keepHighestDropsTheRest() {
        DiceResult r = rollerReturning(6, 1, 5, 3).roll("4d6kh3");
        assertEquals(14, r.total());
        assertEquals("4d6kh3 [6, (1), 5, 3]", r.breakdown());
    }

    @Test
    void keepLowestForDisadvantage() {
        assertEquals(4, rollerReturning(17, 4).roll("2d20kl1").total());
    }

    @Test
    void explodingDieRollsAgainOnMax() {
        DiceResult r = rollerReturning(10, 10, 3).roll("d10!");
        assertEquals(23, r.total());
        assertEquals("d10! [10, 10, 3]", r.breakdown());
    }

    @Test
    void rejectsNonsense() {
        DiceRoller roller = rollerReturning();
        assertThrows(IllegalArgumentException.class, () -> roller.roll("banana"));
        assertThrows(IllegalArgumentException.class, () -> roller.roll(""));
        assertThrows(IllegalArgumentException.class, () -> roller.roll("1000d6"));
        assertThrows(IllegalArgumentException.class, () -> roller.roll("d1"));
    }
}
