package com.logcollector;

import java.util.Map;

/**
 * 日志收集器监控接口
 */
public interface LogCollectorMonitor {
    /**
     * 获取总日志数
     */
    long getTotalLogs();

    /**
     * 获取丢弃日志数
     */
    long getDroppedLogs();

    /**
     * 获取已写入日志数
     */
    long getWrittenLogs();

    /**
     * 获取各级别日志统计
     */
    Map<String, Long> getLevelStats();

    /**
     * 获取丢弃率
     */
    double getDropRate();

    /**
     *获取缓冲区当前大小
     */
    int getBufferSize();
}
