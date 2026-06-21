package com.reckless.bank.recklessbank.service;

import com.reckless.bank.recklessbank.domain.CircularBuffer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CircularBufferTest {

    @Test
    void returnsItemsNewestFirst() {
        CircularBuffer<Integer> buffer = new CircularBuffer<>(5);
        buffer.add(1);
        buffer.add(2);
        buffer.add(3);

        assertEquals(List.of(3, 2, 1), buffer.getAllNewestFirst());
    }

    @Test
    void overwritesOldestWhenCapacityExceeded() {
        CircularBuffer<Integer> buffer = new CircularBuffer<>(3);
        for (int i = 1; i <= 5; i++) {
            buffer.add(i);
        }

        assertEquals(3, buffer.size());
        assertEquals(List.of(5, 4, 3), buffer.getAllNewestFirst());
    }

    @Test
    void neverExceedsConfiguredCapacity() {
        CircularBuffer<Integer> buffer = new CircularBuffer<>(50);
        for (int i = 0; i < 10_000; i++) {
            buffer.add(i);
        }

        assertEquals(50, buffer.size());
        List<Integer> all = buffer.getAllNewestFirst();
        assertEquals(9999, all.get(0));
        assertEquals(9950, all.get(49));
    }

    @Test
    void rejectsNonPositiveCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new CircularBuffer<Integer>(0));
        assertThrows(IllegalArgumentException.class, () -> new CircularBuffer<Integer>(-1));
    }
}