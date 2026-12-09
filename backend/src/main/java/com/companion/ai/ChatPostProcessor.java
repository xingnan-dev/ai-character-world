package com.companion.ai;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runs asynchronous chat post-processing (memory, relationship and growth) outside the SSE
 * request path. The assistant reply is persisted before a task is submitted, so client
 * completion never waits for these auxiliary model calls.
 *
 * <p>The executor is a managed single worker with a bounded queue. Work for one chat exchange
 * runs as one task, preserving the existing memory -> relationship -> growth order and keeping
 * rounds FIFO. When the queue is full or the application is shutting down, the task is skipped
 * and logged; the already-saved reply is unaffected. There is no durable retry or crash
 * compensation: a process crash can still lose queued post-processing.</p>
 */
@Slf4j
@Component
public class ChatPostProcessor {

    static final int QUEUE_CAPACITY = 64;
    private static final long SHUTDOWN_WAIT_SECONDS = 30;

    private final Executor executor;
    private final boolean managed;
    private final AtomicLong submitted = new AtomicLong();
    private final AtomicLong finished = new AtomicLong();

    public ChatPostProcessor() {
        this(new ThreadPoolExecutor(
                1, 1, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(QUEUE_CAPACITY),
                runnable -> {
                    Thread thread = new Thread(runnable, "chat-post-processing");
                    thread.setDaemon(false);
                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy()
        ), true);
    }

    /** Visible for unit tests that need a custom executor or synchronous execution. */
    ChatPostProcessor(Executor executor, boolean managed) {
        this.executor = executor;
        this.managed = managed;
    }

    public boolean submit(String requestId, Long userId, Long sessionId, Long assistantMessageId, Runnable task) {
        long acceptedAt = System.nanoTime();
        submitted.incrementAndGet();
        try {
            executor.execute(() -> {
                long startedAt = System.nanoTime();
                try {
                    task.run();
                } catch (Exception error) {
                    log.warn("Chat post-processing failed requestId={}, assistantMessageId={}: {}",
                            requestId, assistantMessageId, error.getMessage());
                } finally {
                    finished.incrementAndGet();
                    log.info("CHAT_TIMING postprocess_task_done requestId={} assistantMessageId={} queueWaitMs={} durationMs={}",
                            requestId, assistantMessageId,
                            elapsedMs(acceptedAt, startedAt), elapsedMs(startedAt, System.nanoTime()));
                }
            });
            return true;
        } catch (RuntimeException rejected) {
            submitted.decrementAndGet();
            log.warn("Chat post-processing skipped (queue full or executor shutting down) requestId={}, assistantMessageId={}, userId={}, sessionId={}",
                    requestId, assistantMessageId, userId, sessionId);
            return false;
        }
    }

    /** Waits until every accepted task has finished. Intended for tests and shutdown diagnostics. */
    public boolean awaitIdle(long timeoutMillis) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        while (submitted.get() != finished.get()) {
            if (System.nanoTime() >= deadline) {
                return false;
            }
            Thread.sleep(10);
        }
        return true;
    }

    public long pendingCount() {
        return Math.max(0, submitted.get() - finished.get());
    }

    @PreDestroy
    public void shutdown() {
        if (!managed || !(executor instanceof ExecutorService service)) {
            return;
        }
        service.shutdown();
        try {
            if (!service.awaitTermination(SHUTDOWN_WAIT_SECONDS, TimeUnit.SECONDS)) {
                log.warn("Chat post-processing did not finish within {}s during shutdown; dropping queued tasks",
                        SHUTDOWN_WAIT_SECONDS);
                service.shutdownNow();
            }
        } catch (InterruptedException interrupted) {
            service.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private static long elapsedMs(long fromNanos, long toNanos) {
        return TimeUnit.NANOSECONDS.toMillis(Math.max(0, toNanos - fromNanos));
    }
}
