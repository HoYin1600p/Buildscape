package com.kingodogo.buildscape.rewards;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Fetch tokens for async API callbacks and the recorded rewards stateVersion. */
class RewardFetchStateTest {

    @Test
    void resultFromAnOlderFetchIsStale() {
        FetchGenerations generations = new FetchGenerations();
        UUID player = UUID.randomUUID();
        UUID other = UUID.randomUUID();

        long first = generations.begin(player);
        assertTrue(generations.isCurrent(player, first));
        long otherToken = generations.begin(other);

        // A reconnect or refresh starts a newer fetch: the first one's result must be ignored.
        long second = generations.begin(player);
        assertFalse(generations.isCurrent(player, first));
        assertTrue(generations.isCurrent(player, second));

        // Leaving makes every token stale; other players are not affected.
        generations.end(player);
        assertFalse(generations.isCurrent(player, second));
        assertTrue(generations.isCurrent(other, otherToken));

        // A token from before the leave stays stale after the player comes back.
        long afterRejoin = generations.begin(player);
        assertFalse(generations.isCurrent(player, second));
        assertTrue(generations.isCurrent(player, afterRejoin));
        assertFalse(generations.isCurrent(null, afterRejoin));
    }

    @Test
    void refreshRequestsDuringAnInFlightFetchDoNotMakeItsAnswerStale() {
        FetchGenerations generations = new FetchGenerations();
        UUID player = UUID.randomUUID();

        long joinFetch = generations.begin(player);
        // A client spamming refresh requests (or a retry) while the fetch is running starts nothing.
        for (int i = 0; i < 50; i++) {
            assertEquals(FetchGenerations.NONE, generations.beginIfIdle(player));
        }
        assertTrue(generations.isCurrent(player, joinFetch), "the running fetch's answer must still apply");

        // Once that answer is applied, the next refresh may start a new fetch, which is then the current one.
        generations.finish(player, joinFetch);
        long refresh = generations.beginIfIdle(player);
        assertNotEquals(FetchGenerations.NONE, refresh);
        assertTrue(generations.isCurrent(player, refresh));
        assertEquals(FetchGenerations.NONE, generations.beginIfIdle(player));

        // Finishing with a stale token does not free the newer fetch's slot.
        generations.finish(player, joinFetch);
        assertEquals(FetchGenerations.NONE, generations.beginIfIdle(player));

        // Leaving clears the in-flight fetch; the player's next fetch starts fresh.
        generations.end(player);
        assertFalse(generations.isCurrent(player, refresh));
        long next = generations.beginIfIdle(player);
        assertNotEquals(FetchGenerations.NONE, next);
        assertTrue(generations.isCurrent(player, next));
    }

    @Test
    void ifUnknownRecordKeepsAKnownNewerVersion() {
        StateVersionTracker tracker = new StateVersionTracker();
        assertNull(tracker.get());
        tracker.noteIfUnknown("  ");
        assertNull(tracker.get());

        tracker.noteIfUnknown("v1");
        assertEquals("v1", tracker.get());
        tracker.note("v2");
        tracker.noteIfUnknown("v1");
        assertEquals("v2", tracker.get());
        tracker.note(null);
        assertEquals("v2", tracker.get());
    }

    @Test
    void concurrentIfUnknownRecordsNeverReplaceANewerVersion() throws Exception {
        for (int round = 0; round < 200; round++) {
            StateVersionTracker tracker = new StateVersionTracker();
            CountDownLatch start = new CountDownLatch(1);
            List<Thread> threads = new ArrayList<>();
            threads.add(new Thread(() -> {
                awaitQuietly(start);
                tracker.note("v2");
            }));
            for (int i = 0; i < 8; i++) {
                threads.add(new Thread(() -> {
                    awaitQuietly(start);
                    tracker.noteIfUnknown("v1");
                }));
            }
            threads.forEach(Thread::start);
            start.countDown();
            for (Thread thread : threads) {
                thread.join(TimeUnit.SECONDS.toMillis(10));
                assertFalse(thread.isAlive(), "a recording thread did not finish");
            }
            // Whatever the order, the newer version written with note() is what stays recorded.
            assertEquals("v2", tracker.get(), "round " + round);
        }
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
