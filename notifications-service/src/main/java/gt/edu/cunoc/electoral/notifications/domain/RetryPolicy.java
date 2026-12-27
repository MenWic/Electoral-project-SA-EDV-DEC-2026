package gt.edu.cunoc.electoral.notifications.domain;

import java.time.Duration;

// Cuántas veces se intenta un envío y cuánto se espera entre intentos: cada espera dobla la anterior
public record RetryPolicy(int maxAttempts, Duration initialDelay) {
    boolean allowsAnotherAfter(int attempts) {
        return attempts < maxAttempts;
    }

    Duration delayAfter(int attempts) {
        return initialDelay.multipliedBy(1L << (attempts - 1));
    }
}
