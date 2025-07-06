package net.lab.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * FIXED FlowControlService - Enhanced performance and better timeout handling
 */
@Service
public class FlowControlService {

    private static final Logger logger = LoggerFactory.getLogger(FlowControlService.class);

    // FIXED: Increased from 1 to 3 concurrent requests for better performance
    private final Semaphore requestSemaphore = new Semaphore(3);
    private final AtomicInteger activeRequests = new AtomicInteger(0);

    /**
     * ENHANCED: Execute task with flow control and better error handling
     */
    public <T> Mono<T> executeWithFlowControl(String operation, Mono<T> task) {
        return Mono.fromCallable(() -> {
                    try {
                        // OPTIMIZED: Reduced wait time from indefinite to 30 seconds
                        boolean acquired = requestSemaphore.tryAcquire(30, java.util.concurrent.TimeUnit.SECONDS);
                        if (!acquired) {
                            throw new RuntimeException("Could not acquire API slot within 30 seconds for: " + operation);
                        }
                        int active = activeRequests.incrementAndGet();
                        logger.info("🔒 ACQUIRED slot for: {} (Active: {}/3)", operation, active);
                        return true;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Interrupted while waiting for API slot", e);
                    }
                })
                .flatMap(acquired -> task
                        .timeout(Duration.ofSeconds(45)) // REDUCED: 45 second timeout instead of 90
                        .retryWhen(Retry.backoff(2, Duration.ofSeconds(2)) // REDUCED: 2 retries with 2 second delays
                                .filter(throwable -> {
                                    boolean shouldRetry = throwable instanceof java.util.concurrent.TimeoutException ||
                                            throwable.getMessage().contains("timeout") ||
                                            throwable.getMessage().contains("503") ||
                                            throwable.getMessage().contains("AsyncRequestTimeoutException") ||
                                            throwable.getMessage().contains("ConnectTimeoutException");
                                    if (shouldRetry) {
                                        logger.warn("🔄 RETRYING: {} due to: {}", operation, throwable.getMessage());
                                    }
                                    return shouldRetry;
                                }))
                        .doOnSuccess(result -> logger.debug("✅ SUCCESS: {}", operation))
                        .doOnError(error -> logger.error("❌ FINAL ERROR: {} - {}", operation, error.getMessage()))
                        .doFinally(signalType -> {
                            int active = activeRequests.decrementAndGet();
                            requestSemaphore.release();
                            logger.debug("🔓 RELEASED slot for: {} (Active: {})", operation, active);
                        })
                );
    }

    /**
     * NEW: Execute task with custom timeout
     */
    public <T> Mono<T> executeWithCustomTimeout(String operation, Mono<T> task, Duration timeout) {
        return Mono.fromCallable(() -> {
                    try {
                        boolean acquired = requestSemaphore.tryAcquire(20, java.util.concurrent.TimeUnit.SECONDS);
                        if (!acquired) {
                            throw new RuntimeException("Could not acquire API slot within 20 seconds for: " + operation);
                        }
                        int active = activeRequests.incrementAndGet();
                        logger.info("🔒 ACQUIRED slot for: {} (Active: {}/3, Timeout: {}s)",
                                operation, active, timeout.getSeconds());
                        return true;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Interrupted while waiting for API slot", e);
                    }
                })
                .flatMap(acquired -> task
                        .timeout(timeout)
                        .retryWhen(Retry.backoff(1, Duration.ofSeconds(1)) // Single retry for custom timeout
                                .filter(throwable -> {
                                    boolean shouldRetry = throwable instanceof java.util.concurrent.TimeoutException ||
                                            throwable.getMessage().contains("timeout");
                                    if (shouldRetry) {
                                        logger.warn("🔄 QUICK RETRY: {} due to: {}", operation, throwable.getMessage());
                                    }
                                    return shouldRetry;
                                }))
                        .doOnSuccess(result -> logger.debug("✅ SUCCESS: {}", operation))
                        .doOnError(error -> logger.warn("❌ ERROR: {} - {}", operation, error.getMessage()))
                        .doFinally(signalType -> {
                            int active = activeRequests.decrementAndGet();
                            requestSemaphore.release();
                            logger.debug("🔓 RELEASED slot for: {} (Active: {})", operation, active);
                        })
                );
    }

    /**
     * NEW: Execute without flow control for fast operations
     */
    public <T> Mono<T> executeDirectly(String operation, Mono<T> task) {
        return task
                .timeout(Duration.ofSeconds(10)) // Short timeout for direct operations
                .doOnSuccess(result -> logger.debug("✅ DIRECT SUCCESS: {}", operation))
                .doOnError(error -> logger.warn("❌ DIRECT ERROR: {} - {}", operation, error.getMessage()));
    }

    /**
     * NEW: Get current system status
     */
    public String getSystemStatus() {
        int active = activeRequests.get();
        int available = requestSemaphore.availablePermits();
        return String.format("Active: %d/3, Available: %d", active, available);
    }

    /**
     * NEW: Check if system is overloaded
     */
    public boolean isOverloaded() {
        return requestSemaphore.availablePermits() == 0;
    }
}