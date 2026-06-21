package com.reckless.bank.recklessbank.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Fixed-capacity circular (ring) buffer holding the most recent N items.
 *
 * Why this and not a List?
 *  - A plain ArrayList that we trim on every insert (remove(0) when size > 50)
 *    is O(n) per insert because remove(0) shifts every remaining element.
 *  - A LinkedList avoids the shift, but every node is a separate heap object
 *    with next/prev pointers - more memory overhead and worse cache locality
 *    than a flat array.
 *  - This circular buffer uses one fixed-size array allocated once. Inserts
 *    are O(1), there is no resizing, and the memory footprint is exactly
 *    `capacity` slots - it never grows past that, which is what "fast and
 *    memory efficient" in the spec is pointing at.
 *
 * Thread-safety: synchronized at this level (not delegated to the caller),
 * since this buffer can be read (GET /transfers) while being written
 * (a transfer just happened) concurrently.
 *
 * @param <T> type of item stored (here: Transfer)
 */
public class CircularBuffer<T> {

    /**
     * I chose a fixed-size array because operations like adding and removing are
     * constant time, O(1), as long as we avoid resizing. In contrast, an ArrayList
     * could have O(n) complexity if it needs to resize, and a linked list would have
     * O(n) for access since you'd have to traverse the nodes. So, the array keeps operations
     * fast and predictable.
     */
    private final Object[] buffer;
    private final int capacity;
    private int head = 0;   // index of the oldest element
    private int size = 0;   // current number of elements (<= capacity)

    public CircularBuffer(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
        this.buffer = new Object[capacity];
    }

    /**
     * Adds a new item. If the buffer is full, the oldest item is silently
     * overwritten - this is the desired "keep only the last N" behaviour.
     * O(1) time, no allocation beyond the initial array.
     * synchronize added for thread safety
     */
    public synchronized void add(T item) {
        int nextInsertionIndex = (head + size) % capacity;
        buffer[nextInsertionIndex] = item;
        //put it in a way, we insert an element and then we shall increase the size,
        //we have to check whether we shall increase the size or increase the head.
        if (size < capacity) {
            size++;
        } else {
            // buffer was already full: the slot we just overwrote was `head`,
            // so the new oldest element is the next one along
            head = (head + 1) % capacity;
        }
    }

    /**
     * Returns a snapshot list, oldest first, newest last.
     * A copy is returned (not a view) so callers can't mutate internal state
     * and so it's safe to read while concurrent writes happen.
     */
    @SuppressWarnings("unchecked")
    public synchronized List<T> getAllOldestFirst() {
        List<T> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            result.add((T) buffer[(head + i) % capacity]);
        }
        return result;
    }

    /** Same as {@link #getAllOldestFirst()} but newest first - usually what a UI wants. */
    public synchronized List<T> getAllNewestFirst() {
        List<T> oldestFirst = getAllOldestFirst();
        Collections.reverse(oldestFirst);
        return oldestFirst;
    }

    public synchronized int size() {
        return size;
    }
}