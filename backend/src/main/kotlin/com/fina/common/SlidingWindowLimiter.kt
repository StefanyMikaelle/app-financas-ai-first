package com.fina.common

import java.time.Duration
import java.time.Instant
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap

/** In-memory sliding-window counter per key (single instance; use Redis or similar when scaling out). */
class SlidingWindowLimiter(private val limit: Int, private val window: Duration) {
    private val hits = ConcurrentHashMap<Any, ArrayDeque<Instant>>()

    private val calls = java.util.concurrent.atomic.AtomicLong()

    /** Drops keys with no hits inside the window so unverified keys (e.g. login e-mails) can't grow memory forever. */
    private fun evictIdle(cutoff: Instant) {
        hits.entries.removeIf { (_, q) -> synchronized(q) { q.peekLast()?.isBefore(cutoff) ?: true } }
    }

    private fun <T> withWindow(key: Any, block: (ArrayDeque<Instant>) -> T): T {
        if (calls.incrementAndGet() % 1000 == 0L) evictIdle(Instant.now().minus(window))
        val queue = hits.computeIfAbsent(key) { ArrayDeque() }
        return synchronized(queue) {
            val cutoff = Instant.now().minus(window)
            while (queue.isNotEmpty() && queue.peekFirst().isBefore(cutoff)) queue.pollFirst()
            block(queue)
        }
    }

    fun isBlocked(key: Any) = withWindow(key) { it.size >= limit }

    fun record(key: Any) = withWindow(key) { it.addLast(Instant.now()) }

    /** Gives back the most recent hit (e.g. a successful login or a request rejected elsewhere). */
    fun release(key: Any) = withWindow(key) { it.pollLast() }

    fun tryAcquire(key: Any) = withWindow(key) { q -> (q.size < limit).also { ok -> if (ok) q.addLast(Instant.now()) } }
}
