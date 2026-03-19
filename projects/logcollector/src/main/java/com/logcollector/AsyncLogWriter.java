package com.logcollector;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * 异步日志写入器，使用线程池和阻塞队列实现批量异步写入
 * @param <T> 日志条目类型
 */
public class AsyncLogWriter<T> {
    private final BlockingQueue<T> queue;
    private final ExecutorService executor;
    private final Consumer<List<T>> batchWriter;
    private final int batchSize;
    private final long flushIntervalMillis;
    private final AtomicBoolean running;
    private final LogStats stats;

    /**
     * 创建异步日志写入器
     * @param queueSize 队列大小
     * @param threadPoolSize 线程池大小
     * @param batchSize 批量写入大小
     * @param flushIntervalMillis 刷新间隔（毫秒）
     * @param batchWriter 批量写入处理器
     */
    public AsyncLogWriter(int queueSize, int threadPoolSize, int batchSize,
                          long flushIntervalMillis, Consumer<List<T>> batchWriter) {
        if (queueSize <= 0 || threadPoolSize <= 0 || batchSize <= 0) {
            throw new IllegalArgumentException("Queue size, thread pool size, and batch size must be positive");
        }
        if (batchWriter == null) {
            throw new NullPointerException("Batch writer cannot be null");
        }

        this.queue = new LinkedBlockingQueue<>(queueSize);
        this.executor = Executors.newFixedThreadPool(threadPoolSize, new NamedThreadFactory("async-log-writer"));
        this.batchWriter = batchWriter;
        this.batchSize = batchSize;
        this.flushIntervalMillis = flushIntervalMillis;
        this.running = new AtomicBoolean(true);
        this.stats = new LogStats();

        // 启动消费者线程
        for (int i = 0; i < threadPoolSize; i++) {
            executor.submit(this::consume);
        }
    }

    /**
     * 简化构造函数
     */
    public AsyncLogWriter(int queueSize, int threadPoolSize, Consumer<List<T>> batchWriter) {
        this(queueSize, threadPoolSize, 100, 1000, batchWriter);
    }

    /**
     * 提交日志条目（非阻塞）
     * @param log 日志条目
     * @return true如果提交成功，false如果队列已满
     */
    public boolean submit(T log) {
        if (log == null) {
            return false;
        }

        stats.incrementTotal();
        boolean success = queue.offer(log);
        if (!success) {
            stats.incrementDropped();
        }
        return success;
    }

    /**
     * 批量提交日志条目
     * @param logs 日志条目列表
     * @return 成功提交的数量
     */
    public int submitAll(List<T> logs) {
        if (logs == null || logs.isEmpty()) {
            return 0;
        }

        int successCount = 0;
        for (T log : logs) {
            if (submit(log)) {
                successCount++;
            }
        }
        return successCount;
    }

    /**
     * 消费者线程的主循环
     */
    private void consume() {
        List<T> batch = new ArrayList<>(batchSize);
        long lastFlushTime = System.currentTimeMillis();

        while (running.get()) {
            try {
                // 等待数据到达
                T item = queue.poll(100, TimeUnit.MILLISECONDS);

                if (item != null) {
                    batch.add(item);
                }

                long currentTime = System.currentTimeMillis();
                boolean shouldFlush = batch.size() >= batchSize ||
                                    (batch.size() > 0 && currentTime - lastFlushTime >= flushIntervalMillis) ||
                                    (item == null && batch.size() > 0 && queue.isEmpty());

                if (shouldFlush) {
                    if (!batch.isEmpty()) {
                        writeBatch(batch);
                        batch.clear();
                    }
                    lastFlushTime = currentTime;
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                stats.incrementError();
                // 继续运行，不中断消费线程
            }
        }

        // 处理剩余日志
        if (!batch.isEmpty()) {
            writeBatch(batch);
        }

        // 处理队列中剩余的所有日志
        drainRemaining();
    }

    /**
     * 写入批量日志
     */
    private void writeBatch(List<T> batch) {
        try {
            batchWriter.accept(batch);
            stats.addWritten(batch.size());
        } catch (Exception e) {
            stats.addError(batch.size());
            throw e;
        }
    }

    /**
     * 排空队列中剩余的日志
     */
    private void drainRemaining() {
        List<T> remaining = new ArrayList<>(batchSize);
        while (!queue.isEmpty()) {
            remaining.clear();
            queue.drainTo(remaining, batchSize);
            if (!remaining.isEmpty()) {
                writeBatch(remaining);
            }
        }
    }

    /**
     * 获取统计信息
     */
    public LogStats getStats() {
        return stats;
    }

    /**
     * 获取队列中待处理的日志数量
     */
    public int getQueueSize() {
        return queue.size();
    }

    /**
     * 获取剩余容量
     */
    public int getRemainingCapacity() {
        return queue.remainingCapacity();
    }

    /**
     * 优雅关闭
     */
    public void shutdown() {
        shutdown(10, TimeUnit.SECONDS);
    }

    /**
     * 优雅关闭，指定超时时间
     */
    public void shutdown(long timeout, TimeUnit unit) {
        running.set(false);
        executor.shutdown();
        try {
            if (!executor.awaitTermination(timeout, unit)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 强制关闭（不处理剩余日志）
     */
    public void shutdownNow() {
        running.set(false);
        executor.shutdownNow();
    }

    /**
     * 命名线程工厂
     */
    private static class NamedThreadFactory implements ThreadFactory {
        private final String namePrefix;
        private final AtomicInteger threadNumber = new AtomicInteger(1);

        NamedThreadFactory(String namePrefix) {
            this.namePrefix = namePrefix;
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, namePrefix + "-" + threadNumber.getAndIncrement());
            thread.setDaemon(false);
            return thread;
        }
    }
}
