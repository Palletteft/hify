package com.hify.common.resilience;

import com.hify.common.http.LlmApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Callable;

@Slf4j
@Service
public class CircuitBreakerService {

    private final io.github.resilience4j.circuitbreaker.CircuitBreakerConfig defaultConfig;
    private final Map<String, io.github.resilience4j.circuitbreaker.CircuitBreaker> breakerMap = new ConcurrentHashMap<>();
    private final Map<String, io.github.resilience4j.retry.Retry> retryMap = new ConcurrentHashMap<>();

    public CircuitBreakerService() {
        this.defaultConfig = io.github.resilience4j.circuitbreaker.CircuitBreakerConfig.custom()
                .slidingWindowType(io.github.resilience4j.circuitbreaker.CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .permittedNumberOfCallsInHalfOpenState(3)
                .build();
    }

    public <T> T execute(String providerName, Callable<T> callable) {
        io.github.resilience4j.circuitbreaker.CircuitBreaker breaker = getOrCreateBreaker(providerName);
        io.github.resilience4j.retry.Retry retry = getOrCreateRetry(providerName);

        Callable<T> protectedCall = io.github.resilience4j.circuitbreaker.CircuitBreaker
                .decorateCallable(breaker, callable);
        protectedCall = io.github.resilience4j.retry.Retry
                .decorateCallable(retry, protectedCall);

        try {
            return protectedCall.call();
        } catch (Exception e) {
            if (e instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException(e);
        }
    }

    private io.github.resilience4j.circuitbreaker.CircuitBreaker getOrCreateBreaker(String name) {
        return breakerMap.computeIfAbsent(name, key -> {
            io.github.resilience4j.circuitbreaker.CircuitBreaker breaker =
                    io.github.resilience4j.circuitbreaker.CircuitBreaker.of("llm-" + key, defaultConfig);
            breaker.getEventPublisher()
                    .onStateTransition(event ->
                            log.warn("[熔断器] {} → {}→{}", event.getCircuitBreakerName(),
                                    event.getStateTransition().getFromState(),
                                    event.getStateTransition().getToState()));
            return breaker;
        });
    }

    private io.github.resilience4j.retry.Retry getOrCreateRetry(String name) {
        return retryMap.computeIfAbsent(name, key -> {
            io.github.resilience4j.retry.RetryConfig config = io.github.resilience4j.retry.RetryConfig.custom()
                    .maxAttempts(3)
                    .intervalFunction(io.github.resilience4j.core.IntervalFunction.ofExponentialBackoff(
                            Duration.ofSeconds(1), 2.0, Duration.ofSeconds(4)))
                    .retryOnException(this::shouldRetry)
                    .build();

            io.github.resilience4j.retry.Retry retry = io.github.resilience4j.retry.Retry.of("llm-" + key, config);
            retry.getEventPublisher()
                    .onRetry(event ->
                            log.warn("[重试] {} → 第{}次重试 ({})", event.getName(),
                                    event.getNumberOfRetryAttempts(), event.getLastThrowable().getMessage()));
            return retry;
        });
    }

    private boolean shouldRetry(Throwable e) {
        if (e instanceof LlmApiException lae) {
            return switch (lae.getErrorType()) {
                case TIMEOUT, CONNECTION_ERROR, SERVER_ERROR -> true;
                case RATE_LIMITED -> true;
                case AUTH_FAILED -> false;
            };
        }
        return true;
    }
}
