package org.cheeseboard.account;

import java.time.Duration;
import java.time.Instant;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Counts wrong passwords per IP address. 10 failures within 15 minutes = blocked
 * until they cool off. Every failure is also logged, so fail2ban can ban repeat offenders later.
 */
@Component
public class LoginAttempts {

    private static final Logger log = LoggerFactory.getLogger(LoginAttempts.class);
    private static final int MAX_FAILURES = 10;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    // IP address -> times of its recent failures
    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public void failed(String ip) {
        log.warn("Failed login from {}", ip);
        failures.computeIfAbsent(ip, k -> new ConcurrentLinkedDeque<>()).add(Instant.now());
    }

    public void succeeded(String ip) {
        failures.remove(ip);
    }

    public boolean blocked(String ip) {
        Deque<Instant> times = failures.get(ip);
        if (times == null) return false;
        Instant cutoff = Instant.now().minus(WINDOW);
        while (!times.isEmpty() && times.peekFirst().isBefore(cutoff)) {
            times.pollFirst(); // forget failures older than the window
        }
        return times.size() >= MAX_FAILURES;
    }

    /** Tests use this to start clean. (Package-private: only code in this package can call it.) */
    void forgetAll() {
        failures.clear();
    }
}
