package com.logcollector;

/**
 * 日志收集器配置类
 */
public class LogCollectorConfig {
    private final int bufferSize;
    private final int writerQueueSize;
    private final int writerThreads;
    private final int batchSize;
    private final long flushIntervalMillis;
    private final double flushThreshold;

    private LogCollectorConfig(Builder builder) {
        this.bufferSize = builder.bufferSize;
        this.writerQueueSize = builder.writerQueueSize;
        this.writerThreads = builder.writerThreads;
        this.batchSize = builder.batchSize;
        this.flushIntervalMillis = builder.flushIntervalMillis;
        this.flushThreshold = builder.flushThreshold;
    }

    public int getBufferSize() {
        return bufferSize;
    }

    public int getWriterQueueSize() {
        return writerQueueSize;
    }

    public int getWriterThreads() {
        return writerThreads;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public long getFlushIntervalMillis() {
        return flushIntervalMillis;
    }

    public double getFlushThreshold() {
        return flushThreshold;
    }

    /**
     * 创建默认配置
     */
    public static LogCollectorConfig defaults() {
        return new Builder().build();
    }

    /**
     * 配置构建器
     */
    public static class Builder {
        private int bufferSize = 10000;
        private int writerQueueSize = 20000;
        private int writerThreads = 2;
        private int batchSize = 100;
        private long flushIntervalMillis = 1000;
        private double flushThreshold = 0.8;

        public Builder bufferSize(int bufferSize) {
            if (bufferSize <= 0) {
                throw new IllegalArgumentException("Buffer size must be positive");
            }
            this.bufferSize = bufferSize;
            return this;
        }

        public Builder writerQueueSize(int writerQueueSize) {
            if (writerQueueSize <= 0) {
                throw new IllegalArgumentException("Writer queue size must be positive");
            }
            this.writerQueueSize = writerQueueSize;
            return this;
        }

        public Builder writerThreads(int writerThreads) {
            if (writerThreads <= 0) {
                throw new IllegalArgumentException("Writer threads must be positive");
            }
            this.writerThreads = writerThreads;
            return this;
        }

        public Builder batchSize(int batchSize) {
            if (batchSize <= 0) {
                throw new IllegalArgumentException("Batch size must be positive");
            }
            this.batchSize = batchSize;
            return this;
        }

        public Builder flushIntervalMillis(long flushIntervalMillis) {
            if (flushIntervalMillis <= 0) {
                throw new IllegalArgumentException("Flush interval must be positive");
            }
            this.flushIntervalMillis = flushIntervalMillis;
            return this;
        }

        public Builder flushThreshold(double flushThreshold) {
            if (flushThreshold <= 0 || flushThreshold > 1) {
                throw new IllegalArgumentException("Flush threshold must be between 0 and 1");
            }
            this.flushThreshold = flushThreshold;
            return this;
        }

        public LogCollectorConfig build() {
            return new LogCollectorConfig(this);
        }
    }
}
