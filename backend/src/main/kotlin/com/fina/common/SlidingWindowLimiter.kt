package com.fina.common

import java.time.Duration
import java.time.Instant
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * In-memory sliding-window counter per key (single instance; use Redis or similar when scaling out).
 * Every read/write of a key runs inside ConcurrentHashMap.compute, so it is atomic with idle eviction.
 */
class SlidingWindowLimiter(private val limit: Int, private val window: Duration) {
    private val hits = ConcurrentHashMap<Any, ArrayDeque<Instant>>()
    private val calls = AtomicLong()

    /** Drops keys with no hits inside the window so unverified keys (e.g. login e-mails) can't grow memory forever. */
    private fun evictIdle(cutoff: Instant) {
        for (key in hits.keys) hits.computeIfPresent(key) { _, q -> if (q.peekLast()?.isBefore(cutoff) != false) null else q }
    }

    private fun <T> withWindow(key: Any, block: (ArrayDeque<Instant>) -> T): T {
        val now = Instant.now()
        if (calls.incrementAndGet() % 1000 == 0L) evictIdle(now.minus(window))
        var result: T? = null
        hits.compute(key) { _, existing ->
            val queue = existing ?: ArrayDeque()
            val cutoff = now.minus(window)
            while (queue.isNotEmpty() && queue.peekFirst().isBefore(cutoff)) queue.pollFirst()
            result = block(queue)
            queue
        }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    /** Reserves a slot and returns its token, or null when the key is over the limit. */
    fun tryAcquire(key: Any): Instant? = withWindow(key) { q ->
        if (q.size < limit) Instant.now().also { q.addLast(it) } else null
    }

    /** Gives back exactly the slot reserved by [tryAcquire] (e.g. a successful login or a request rejected elsewhere). */
    fun release(key: Any, token: Instant) {
        withWindow(key) { it.removeFirstOccurrence(token) }
    }
}
