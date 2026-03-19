package com.logcollector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 环形缓冲队列，使用ConcurrentLinkedQueue和AtomicInteger实现线程安全的环形缓冲
 * @param <T> 队列元素类型
 */
public class RingBufferLogQueue<T> {
    private final ConcurrentLinkedQueue<T> buffer;
    private final AtomicInteger size;
    private final int capacity;

    /**
     * 创建环形缓冲队列
     * @param capacity 队列容量
     */
    public RingBufferLogQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.buffer = new ConcurrentLinkedQueue<>();
        this.size = new AtomicInteger(0);
        this.capacity = capacity;
    }

    /**
     * 尝试向队列添加元素（非阻塞）
     * @param item 要添加的元素
     * @return true如果添加成功，false如果队列已满
     */
    public boolean offer(T item) {
        if (item == null) {
            throw new NullPointerException("Item cannot be null");
        }

        // 快速路径检查
        if (size.get() >= capacity) {
            return false;
        }

        buffer.offer(item);
        size.incrementAndGet();
        return true;
    }

    /**
     * 从队列中移除并返回一个元素（非阻塞）
     * @return 队列头元素，如果队列为空则返回null
     */
    public T poll() {
        T item = buffer.poll();
        if (item != null) {
            size.decrementAndGet();
        }
        return item;
    }

    /**
     * 将多个元素从队列中取出并添加到目标集合
     * @param target 目标集合
     * @param maxElements 最多取出的元素数量
     * @return 实际取出的元素数量
     */
    public int drainTo(Collection<T> target, int maxElements) {
        if (target == null) {
            throw new NullPointerException("Target collection cannot be null");
        }
        if (maxElements <= 0) {
            return 0;
        }

        int drained = 0;
        while (drained < maxElements) {
            T item = buffer.poll();
            if (item == null) {
                break;
            }
            target.add(item);
            drained++;
        }
        size.addAndGet(-drained);
        return drained;
    }

    /**
     * 将队列中的所有元素取出
     * @return 包含所有元素的列表
     */
    public List<T> drainAll() {
        List<T> result = new ArrayList<>(size.get());
        drainTo(result, capacity);
        return result;
    }

    /**
     * 获取队列当前大小
     * @return 队列中元素数量
     */
    public int size() {
        return size.get();
    }

    /**
     * 获取队列容量
     * @return 队列最大容量
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * 检查队列是否为空
     * @return true如果队列为空
     */
    public boolean isEmpty() {
        return size.get() == 0;
    }

    /**
     * 检查队列是否已满
     * @return true如果队列已满
     */
    public boolean isFull() {
        return size.get() >= capacity;
    }

    /**
     * 获取队列使用率（已用容量百分比）
     * @return 使用率 0.0 - 1.0
     */
    public double getUsage() {
        return (double) size.get() / capacity;
    }

    @Override
    public String toString() {
        return String.format("RingBufferLogQueue{size=%d, capacity=%d, usage=%.2f%%}",
                size(), capacity, getUsage() * 100);
    }
}
