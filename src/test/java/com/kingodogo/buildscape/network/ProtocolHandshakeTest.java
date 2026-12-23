package com.kingodogo.buildscape.network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class ProtocolHandshakeTest {

    @Test
    void onlyTheSameProtocolVersionIsCompatible() {
        assertTrue(ModPackets.isCompatible(ModPackets.PROTOCOL_VERSION));
        assertFalse(ModPackets.isCompatible(ModPackets.PROTOCOL_VERSION + 1));
        assertFalse(ModPackets.isCompatible(ModPackets.PROTOCOL_VERSION - 1));
        assertFalse(ModPackets.isCompatible(0));
    }

    @Test
    void mismatchMessageNamesBothVersions() {
        String message = ModPackets.mismatchMessage("server", 99);
        assertTrue(message.contains("99"));
        assertTrue(message.contains(Integer.toString(ModPackets.PROTOCOL_VERSION)));
        assertTrue(message.contains("same BuildScape version"));
    }
}
