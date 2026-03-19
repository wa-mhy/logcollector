package com.logcollector;

import java.util.concurrent.atomic.LongAdder;

/**
 * 日志统计信息，使用LongAdder实现高性能统计
 */
public class LogStats {
    private final LongAdder totalLogs = new LongAdder();
    private final LongAdder droppedLogs = new LongAdder();
    private final LongAdder writtenLogs = new LongAdder();
    private final LongAdder errorLogs = new LongAdder();

    /**
     * 增加总日志计数
     */
    public void incrementTotal() {
        totalLogs.increment();
    }

    /**
     * 批量增加总日志计数
     */
    public void addTotal(long count) {
        totalLogs.add(count);
    }

    /**
     * 增加丢弃日志计数
     */
    public void incrementDropped() {
        droppedLogs.increment();
    }

    /**
     * 批量增加丢弃日志计数
     */
    public void addDropped(long count) {
        droppedLogs.add(count);
    }

    /**
     * 增加已写入日志计数
     */
    public void incrementWritten() {
        writtenLogs.increment();
    }

    /**
     * 批量增加已写入日志计数
     */
    public void addWritten(long count) {
        writtenLogs.add(count);
    }

    /**
     * 增加错误日志计数
     */
    public void incrementError() {
        errorLogs.increment();
    }

    /**
     * 批量增加错误日志计数
     */
    public void addError(long count) {
        errorLogs.add(count);
    }

    /**
     * 重置所有统计计数
     */
    public void reset() {
        totalLogs.reset();
        droppedLogs.reset();
        writtenLogs.reset();
        errorLogs.reset();
    }

    /**
     * 获取总日志数
     */
    public long getTotal() {
        return totalLogs.sum();
    }

    /**
     * 获取丢弃日志数
     */
    public long getDropped() {
        return droppedLogs.sum();
    }

    /**
     * 获取已写入日志数
     */
    public long getWritten() {
        return writtenLogs.sum();
    }

    /**
     * 获取错误日志数
     */
    public long getError() {
        return errorLogs.sum();
    }

    /**
     * 获取丢弃率
     */
    public double getDropRate() {
        long total = getTotal();
        return total > 0 ? (double) getDropped() / total : 0.0;
    }

    /**
     * 获取写入成功率
     */
    public double getWriteSuccessRate() {
        long total = getTotal();
        return total > 0 ? (double) getWritten() / total : 0.0;
    }

    @Override
    public String toString() {
        return String.format("LogStats{total=%d, written=%d, dropped=%d, errors=%d, dropRate=%.2f%%}",
                getTotal(), getWritten(), getDropped(), getError(), getDropRate() * 100);
    }
}
