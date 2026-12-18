package org.cheeseboard.dice;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

/** Rolls with SecureRandom: unpredictable, so nobody can guess the next roll. */
@Component
public class SecureDie implements Die {

    private final SecureRandom random = new SecureRandom();

    @Override
    public int roll(int sides) {
        return random.nextInt(sides) + 1;
    }
}
