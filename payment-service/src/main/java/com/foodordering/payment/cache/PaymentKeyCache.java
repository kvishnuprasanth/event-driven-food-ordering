package com.foodordering.payment.cache;

import com.foodordering.payment.config.PaymentProperties;
import com.foodordering.payment.journal.PaymentSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Redis copy of payment keys: fast idempotency checks, per-order locks and the
 * set of in-flight payments.
 *
 * <p>Redis is an accelerator, not the source of truth. Every method degrades
 * gracefully when Redis is unreachable; the Postgres unique constraints
 * (idempotency key, one success per order) still prevent double charges.
 *
 * <pre>
 * pay:{paymentKey}       hash  latest snapshot (expires 7 days after settling)
 * pay:inflight           zset  paymentKey → created-at millis, for recovery
 * idem:{idempotencyKey}  str   paymentKey, SET NX with TTL
 * lock:{name}            str   owner token, SET NX with TTL
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentKeyCache {

    static final String INFLIGHT = "pay:inflight";
    static final String REBUILT_MARKER = "pay:rebuilt-at";
    private static final Duration SETTLED_TTL = Duration.ofDays(7);

    // Delete the lock only if we still own it (a slow owner must not free someone else's lock)
    private static final DefaultRedisScript<Long> RELEASE = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redis;
    private final PaymentProperties props;

    /**
     * Claims an idempotency key for a new payment.
     *
     * @return empty if we claimed it (or Redis is down), otherwise the payment key
     *         that already owns it
     */
    public Optional<String> claimIdempotencyKey(String idempotencyKey, String paymentKey) {
        try {
            String key = "idem:" + idempotencyKey;
            Boolean claimed = redis.opsForValue().setIfAbsent(key, paymentKey, props.idempotencyTtl());
            return Boolean.TRUE.equals(claimed) ? Optional.empty() : Optional.ofNullable(redis.opsForValue().get(key));
        } catch (RuntimeException e) {
            log.warn("Redis unavailable for idempotency check, relying on Postgres constraint: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** @return a token to pass to {@link #release}, or empty if someone else holds the lock */
    public Optional<String> tryLock(String name, Duration ttl) {
        String token = UUID.randomUUID().toString();
        try {
            Boolean ok = redis.opsForValue().setIfAbsent("lock:" + name, token, ttl);
            return Boolean.TRUE.equals(ok) ? Optional.of(token) : Optional.empty();
        } catch (RuntimeException e) {
            log.warn("Redis unavailable for lock {}, continuing without it: {}", name, e.getMessage());
            return Optional.of(token);
        }
    }

    public void release(String name, String token) {
        try {
            redis.execute(RELEASE, List.of("lock:" + name), token);
        } catch (RuntimeException e) {
            log.warn("Could not release lock {} (it will expire): {}", name, e.getMessage());
        }
    }

    public void put(PaymentSnapshot s) {
        try {
            String key = "pay:" + s.paymentKey();
            redis.opsForHash().putAll(key, Map.of(
                    "status", s.status().name(),
                    "orderId", s.orderId(),
                    "amountPaise", Long.toString(s.amountPaise()),
                    "gatewayOrderId", s.gatewayOrderId() == null ? "" : s.gatewayOrderId(),
                    "updatedAt", s.occurredAt().toString()));
            if (s.status().isInFlight()) {
                redis.persist(key);
                redis.opsForZSet().addIfAbsent(INFLIGHT, s.paymentKey(), s.occurredAt().toEpochMilli());
            } else {
                redis.expire(key, SETTLED_TTL);
                redis.opsForZSet().remove(INFLIGHT, s.paymentKey());
            }
        } catch (RuntimeException e) {
            log.warn("Redis write skipped for payment {}: {}", s.paymentKey(), e.getMessage());
        }
    }

    public long inFlightCount() {
        Long n = redis.opsForZSet().zCard(INFLIGHT);
        return n == null ? 0 : n;
    }

    public boolean needsRebuild() {
        return !Boolean.TRUE.equals(redis.hasKey(REBUILT_MARKER));
    }

    public void markRebuilt(String at) {
        redis.opsForValue().set(REBUILT_MARKER, at);
    }
}
