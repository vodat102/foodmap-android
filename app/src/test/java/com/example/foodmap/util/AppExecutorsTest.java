package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class AppExecutorsTest {

    private static final int TIMEOUT_SECONDS = 5;

    @Test
    public void io_runsOnAnotherThread() throws InterruptedException {
        AtomicReference<Thread> worker = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);

        AppExecutors.io().execute(() -> {
            worker.set(Thread.currentThread());
            done.countDown();
        });

        assertTrue(done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        assertNotSame(Thread.currentThread(), worker.get());
    }

    @Test
    public void io_runsTasksInSubmittedOrder() throws InterruptedException {
        int taskCount = 100;
        List<Integer> expected = new ArrayList<>();
        List<Integer> actual = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch done = new CountDownLatch(taskCount);

        for (int i = 0; i < taskCount; i++) {
            int index = i;
            expected.add(index);
            AppExecutors.io().execute(() -> {
                actual.add(index);
                done.countDown();
            });
        }

        assertTrue(done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        assertEquals(expected, actual);
    }
}
