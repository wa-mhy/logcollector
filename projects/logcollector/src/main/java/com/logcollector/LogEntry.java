package com.logcollector;

import java.time.Instant;

/**
 * 日志条目实体类
 */
public class LogEntry {
    private final long timestamp;
    private final String level;
    private final String threadName;
    private final String message;
    private final String loggerName;

    public LogEntry(String level, String message) {
        this(Instant.now().toEpochMilli(), level, Thread.currentThread().getName(), message, "default");
    }

    public LogEntry(long timestamp, String level, String threadName, String message, String loggerName) {
        this.timestamp = timestamp;
        this.level = level;
        this.threadName = threadName;
        this.message = message;
        this.loggerName = loggerName;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getLevel() {
        return level;
    }

    public String getThreadName() {
        return threadName;
    }

    public String getMessage() {
        return message;
    }

    public String getLoggerName() {
        return loggerName;
    }

    @Override
    public String toString() {
        return String.format("[%d] [%s] [%s] %s - %s",
                timestamp, level, threadName, loggerName, message);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LogEntry logEntry = (LogEntry) o;
        return timestamp == logEntry.timestamp &&
                level.equals(logEntry.level) &&
                message.equals(logEntry.message);
    }

    @Override
    public int hashCode() {
        int result = (int) (timestamp ^ (timestamp >>> 32));
        result = 31 * result + level.hashCode();
        result = 31 * result + message.hashCode();
        return result;
    }
}
