package com.logcollector;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 多线程日志收集系统
 * 提供线程安全的日志收集、缓冲和异步写入功能
 */
public class MultiThreadLogCollector implements LogCollectorMonitor {
    private final RingBufferLogQueue<LogEntry> buffer;
    private final AsyncLogWriter<LogEntry> asyncWriter;
    private final LogStats stats;
    private final LogLevelStats levelStats;
    private final List<Consumer<LogEntry>> logListeners;
    private final double flushThreshold;
    private volatile boolean running;

    /**
     * 创建多线程日志收集器
     * @param config 配置对象
     * @param fileWriter 文件写入处理器
     */
    public MultiThreadLogCollector(LogCollectorConfig config, Consumer<List<LogEntry>> fileWriter) {
        if (config == null || fileWriter == null) {
            throw new IllegalArgumentException("Config and fileWriter cannot be null");
        }

        this.buffer = new RingBufferLogQueue<>(config.getBufferSize());
        this.stats = new LogStats();
        this.levelStats = new LogLevelStats();
        this.logListeners = new CopyOnWriteArrayList<>();
        this.flushThreshold = config.getFlushThreshold();
        this.running = true;

        // 装饰器：统计和通知
        Consumer<List<LogEntry>> statsWriter = batch -> {
            try {
                fileWriter.accept(batch);
                stats.addWritten(batch.size());
                notifyListeners(batch);
            } catch (Exception e) {
                stats.addError(batch.size());
                throw e;
            }
        };

        this.asyncWriter = new AsyncLogWriter<>(
                config.getWriterQueueSize(),
                config.getWriterThreads(),
                config.getBatchSize(),
                config.getFlushIntervalMillis(),
                statsWriter
        );
    }

    /**
     * 收集单条日志
     * @param entry 日志条目
     * @return true如果收集成功，false如果缓冲区已满
     */
    public boolean collect(LogEntry entry) {
        if (entry == null) {
            return false;
        }

        if (!running) {
            return false;
        }

        stats.incrementTotal();
        levelStats.increment(entry.getLevel());

        // 通知监听器
        for (Consumer<LogEntry> listener : logListeners) {
            try {
                listener.accept(entry);
            } catch (Exception ignored) {
                // 忽略监听器异常，不影响日志收集
            }
        }

        boolean added = buffer.offer(entry);
        if (!added) {
            stats.incrementDropped();
            return false;
        }

        // 达到阈值时刷新缓冲区
        if (buffer.getUsage() >= flushThreshold) {
            flushBuffer();
        }

        return true;
    }

    /**
     * 收集日志（便捷方法）
     */
    public boolean collect(String level, String message) {
        return collect(new LogEntry(level, message));
    }

    /**
     * 刷新缓冲区
     */
    public void flushBuffer() {
        List<LogEntry> batch = buffer.drainAll();
        if (!batch.isEmpty()) {
            asyncWriter.submitAll(batch);
        }
    }

    /**
     * 通知监听器
     */
    private void notifyListeners(List<LogEntry> batch) {
        for (LogEntry entry : batch) {
            for (Consumer<LogEntry> listener : logListeners) {
                try {
                    listener.accept(entry);
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 添加日志监听器
     */
    public void addLogListener(Consumer<LogEntry> listener) {
        if (listener != null) {
            logListeners.add(listener);
        }
    }

    /**
     * 移除日志监听器
     */
    public void removeLogListener(Consumer<LogEntry> listener) {
        logListeners.remove(listener);
    }

    /**
     * 关闭收集器
     */
    public void shutdown() {
        running = false;
        flushBuffer();
        asyncWriter.shutdown();
    }

    /**
     * 关闭收集器，指定超时
     */
    public void shutdown(long timeout, java.util.concurrent.TimeUnit unit) {
        running = false;
        flushBuffer();
        asyncWriter.shutdown(timeout, unit);
    }

    // LogCollectorMonitor 接口实现

    @Override
    public long getTotalLogs() {
        return stats.getTotal();
    }

    @Override
    public long getDroppedLogs() {
        return stats.getDropped();
    }

    @Override
    public long getWrittenLogs() {
        return stats.getWritten();
    }

    @Override
    public java.util.Map<String, Long> getLevelStats() {
        return levelStats.snapshot();
    }

    @Override
    public double getDropRate() {
        return stats.getDropRate();
    }

    @Override
    public int getBufferSize() {
        return buffer.size();
    }

    /**
     * 获取缓冲区容量
     */
    public int getBufferCapacity() {
        return buffer.getCapacity();
    }

    /**
     * 获取缓冲区使用率
     */
    public double getBufferUsage() {
        return buffer.getUsage();
    }

    /**
     * 获取写入器队列大小
     */
    public int getWriterQueueSize() {
        return asyncWriter.getQueueSize();
    }

    /**
     * 获取统计信息
     */
    public LogStats getStats() {
        return stats;
    }

    /**
     * 获取级别统计
     */
    public LogLevelStats getLevelStatsObject() {
        return levelStats;
    }

    @Override
    public String toString() {
        return String.format("MultiThreadLogCollector{buffer=%s, stats=%s, levelStats=%s, writerQueue=%d}",
                buffer, stats, levelStats, asyncWriter.getQueueSize());
    }
}
