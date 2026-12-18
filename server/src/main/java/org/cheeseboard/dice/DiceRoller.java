package org.cheeseboard.dice;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * Reads a dice expression like "2d20kh1 + 5" or "d10!" and rolls it.
 *
 * Supported pieces, joined with + or -:
 *   7        a plain number
 *   3d6      roll three six-sided dice and add them
 *   d20      same as 1d20
 *   4d6kh3   keep the highest 3 (kl = keep lowest)
 *   d10!     exploding: every max roll adds another die
 */
@Component
public class DiceRoller {

    // One piece of the expression. The groups (in brackets) are:
    // 1 sign, 2 dice count, 3 sides, 4 "!", 5 "h" or "l", 6 how many to keep, 7 plain number
    private static final Pattern TERM = Pattern.compile(
            "([+-]?)(?:(\\d*)d(\\d+)(!?)(?:k([hl]?)(\\d+))?|(\\d+))");

    private static final int MAX_DICE = 100;
    private static final int MAX_SIDES = 1000;
    private static final int MAX_EXPLOSIONS = 100;

    private final Die die;

    public DiceRoller(Die die) {
        this.die = die;
    }

    public DiceResult roll(String expression) {
        String text = expression.toLowerCase().replace(" ", "");
        if (text.isEmpty() || text.length() > 100) {
            throw new IllegalArgumentException("expression must be 1-100 characters");
        }

        Matcher m = TERM.matcher(text);
        int position = 0;
        int total = 0;
        List<String> parts = new ArrayList<>();

        while (position < text.length()) {
            // lookingAt() = "does a piece start exactly here?"
            m.region(position, text.length());
            if (!m.lookingAt() || (position > 0 && m.group(1).isEmpty())) {
                throw new IllegalArgumentException("can't read '" + text.substring(position) + "'");
            }
            int sign = m.group(1).equals("-") ? -1 : 1;

            if (m.group(7) != null) {
                int number = parseLimited(m.group(7), 100_000, "number");
                total += sign * number;
                parts.add(signText(sign, parts) + number);
            } else {
                Term term = rollDice(m);
                total += sign * term.sum();
                parts.add(signText(sign, parts) + term.text());
            }
            position = m.end();
        }
        return new DiceResult(expression.trim(), total, String.join(" ", parts));
    }

    private record Term(int sum, String text) {}

    private Term rollDice(Matcher m) {
        int count = m.group(2).isEmpty() ? 1 : parseLimited(m.group(2), MAX_DICE, "dice count");
        int sides = parseLimited(m.group(3), MAX_SIDES, "sides");
        if (count < 1 || sides < 2) {
            throw new IllegalArgumentException("need at least 1 die with 2 or more sides");
        }
        boolean explode = !m.group(4).isEmpty();

        List<Integer> rolls = new ArrayList<>();
        int explosions = 0;
        for (int i = 0; i < count; i++) {
            int value = die.roll(sides);
            rolls.add(value);
            if (explode && value == sides && explosions < MAX_EXPLOSIONS) {
                explosions++;
                i--; // a max roll on an exploding die earns one more die
            }
        }

        // Work out which rolls count. Dropped ones are shown in (brackets).
        boolean[] kept = new boolean[rolls.size()];
        Arrays.fill(kept, true);
        if (m.group(6) != null) {
            int keep = Math.min(parseLimited(m.group(6), MAX_DICE, "keep"), rolls.size());
            boolean highest = !m.group(5).equals("l");
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < rolls.size(); i++) order.add(i);
            order.sort((a, b) -> highest
                    ? Integer.compare(rolls.get(b), rolls.get(a))
                    : Integer.compare(rolls.get(a), rolls.get(b)));
            Arrays.fill(kept, false);
            for (int i = 0; i < keep; i++) kept[order.get(i)] = true;
        }

        int sum = 0;
        List<String> shown = new ArrayList<>();
        for (int i = 0; i < rolls.size(); i++) {
            if (kept[i]) {
                sum += rolls.get(i);
                shown.add(String.valueOf(rolls.get(i)));
            } else {
                shown.add("(" + rolls.get(i) + ")");
            }
        }
        String label = m.group(0).replaceFirst("^[+-]", "");
        return new Term(sum, label + " [" + String.join(", ", shown) + "]");
    }

    private static int parseLimited(String digits, int max, String what) {
        if (digits.length() > 7 || Integer.parseInt(digits) > max) {
            throw new IllegalArgumentException(what + " can be at most " + max);
        }
        return Integer.parseInt(digits);
    }

    private static String signText(int sign, List<String> partsSoFar) {
        if (sign < 0) return partsSoFar.isEmpty() ? "-" : "- ";
        return partsSoFar.isEmpty() ? "" : "+ ";
    }
}
