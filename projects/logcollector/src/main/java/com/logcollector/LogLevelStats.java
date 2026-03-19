package com.logcollector;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * 日志级别统计，使用ConcurrentHashMap和LongAdder实现线程安全的分级统计
 */
public class LogLevelStats {
    private final ConcurrentHashMap<String, LongAdder> levelCounters = new ConcurrentHashMap<>();

    /**
     * 增加指定级别的日志计数
     */
    public void increment(String level) {
        if (level == null || level.isEmpty()) {
            level = "UNKNOWN";
        }
        levelCounters.computeIfAbsent(level.toUpperCase(), k -> new LongAdder()).increment();
    }

    /**
     * 批量增加指定级别的日志计数
     */
    public void add(String level, long count) {
        if (level == null || level.isEmpty()) {
            level = "UNKNOWN";
        }
        levelCounters.computeIfAbsent(level.toUpperCase(), k -> new LongAdder()).add(count);
    }

    /**
     * 获取指定级别的日志数量
     */
    public long get(String level) {
        if (level == null || level.isEmpty()) {
            level = "UNKNOWN";
        }
        LongAdder counter = levelCounters.get(level.toUpperCase());
        return counter != null ? counter.sum() : 0;
    }

    /**
     * 获取所有级别的统计快照
     */
    public Map<String, Long> snapshot() {
        Map<String, Long> snapshot = new HashMap<>();
        levelCounters.forEach((level, counter) ->
            snapshot.put(level, counter.sum()));
        return snapshot;
    }

    /**
     * 重置所有统计
     */
    public void reset() {
        levelCounters.clear();
    }

    /**
     * 获取总日志数（所有级别）
     */
    public long getTotal() {
        return levelCounters.values().stream()
                .mapToLong(LongAdder::sum)
                .sum();
    }

    @Override
    public String toString() {
        return "LogLevelStats" + snapshot().toString();
    }
}
