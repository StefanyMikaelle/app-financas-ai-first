package com.fina.common

import java.time.Duration
import java.time.Instant
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap

/** In-memory sliding-window counter per key (single instance; use Redis or similar when scaling out). */
class SlidingWindowLimiter(private val limit: Int, private val window: Duration) {
    private val hits = ConcurrentHashMap<Any, ArrayDeque<Instant>>()

    private fun <T> withWindow(key: Any, block: (ArrayDeque<Instant>) -> T): T {
        val queue = hits.computeIfAbsent(key) { ArrayDeque() }
        return synchronized(queue) {
            val cutoff = Instant.now().minus(window)
            while (queue.isNotEmpty() && queue.peekFirst().isBefore(cutoff)) queue.pollFirst()
            block(queue)
        }
    }

    fun isBlocked(key: Any) = withWindow(key) { it.size >= limit }

    fun record(key: Any) = withWindow(key) { it.addLast(Instant.now()) }

    fun tryAcquire(key: Any) = withWindow(key) { q -> (q.size < limit).also { ok -> if (ok) q.addLast(Instant.now()) } }
}
