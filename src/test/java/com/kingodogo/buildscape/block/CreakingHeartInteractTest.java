package com.kingodogo.buildscape.block;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("needs-vanilla-minecraft")
class CreakingHeartInteractTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void cooldownMatchesFortyTicks() {
        assertEquals(40, CreakingHeartBlock.RESIN_COOLDOWN_TICKS);
    }

    @Test
    void activeHeartOnServerReturnsPassWithoutSpawning() {
        AtomicInteger spawns = new AtomicInteger();
        AtomicInteger callbacks = new AtomicInteger();
        InteractionResult result = CreakingHeartBlock.handleInteract(
                true, false, true, spawns::incrementAndGet, callbacks::incrementAndGet);
        assertEquals(InteractionResult.PASS, result);
        assertEquals(0, spawns.get());
        assertEquals(0, callbacks.get());
    }

    @Test
    void inactiveHeartOnServerConsumesAndRunsCallbackWhenResinSpawns() {
        AtomicInteger spawns = new AtomicInteger();
        AtomicInteger callbacks = new AtomicInteger();
        InteractionResult result = CreakingHeartBlock.handleInteract(
                true, false, false, () -> {
                    spawns.incrementAndGet();
                    return 2;
                }, callbacks::incrementAndGet);
        assertEquals(InteractionResult.CONSUME, result);
        assertEquals(1, spawns.get());
        assertEquals(1, callbacks.get());
    }

    @Test
    void inactiveHeartOnServerReturnsPassWhenNoResinSpawns() {
        AtomicInteger spawns = new AtomicInteger();
        AtomicInteger callbacks = new AtomicInteger();
        InteractionResult result = CreakingHeartBlock.handleInteract(
                true, false, false, () -> {
                    spawns.incrementAndGet();
                    return 0;
                }, callbacks::incrementAndGet);
        assertEquals(InteractionResult.PASS, result);
        assertEquals(1, spawns.get());
        assertEquals(0, callbacks.get());
    }

    @Test
    void clientEmptyHandReturnsSuccessWithoutSpawning() {
        AtomicInteger spawns = new AtomicInteger();
        AtomicInteger callbacks = new AtomicInteger();
        InteractionResult result = CreakingHeartBlock.handleInteract(
                true, true, false, spawns::incrementAndGet, callbacks::incrementAndGet);
        assertEquals(InteractionResult.SUCCESS, result);
        assertEquals(0, spawns.get());
        assertEquals(0, callbacks.get());
    }

    @Test
    void nonEmptyHandReturnsPassOnServerAndClient() {
        AtomicInteger spawns = new AtomicInteger();
        AtomicInteger callbacks = new AtomicInteger();
        assertEquals(InteractionResult.PASS, CreakingHeartBlock.handleInteract(
                false, false, false, spawns::incrementAndGet, callbacks::incrementAndGet));
        assertEquals(InteractionResult.PASS, CreakingHeartBlock.handleInteract(
                false, true, false, spawns::incrementAndGet, callbacks::incrementAndGet));
        assertEquals(0, spawns.get());
        assertEquals(0, callbacks.get());
    }
}
