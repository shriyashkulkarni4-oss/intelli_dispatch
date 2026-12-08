package com.intellidispatch.delivery;

import com.intellidispatch.model.Notification;

/**
 * Strategy hook for simulating or executing an individual delivery attempt in Stage 11.
 * Allows deterministic failure/retry injection in tests without sleeping or flaky randomness.
 */
@FunctionalInterface
public interface DeliveryAttemptSimulator {

    /**
     * Executes one delivery attempt. Throw an exception to simulate a transient/permanent failure.
     */
    void attempt(Notification notification, int attemptNumber) throws Exception;
}
