package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.util.RateLimiter;

/**
 * One rate-limited log line for packets that fail to decode or carry trailing bytes, so a peer sending garbage
 * cannot flood the log with a stack trace per packet. The full trace stays available at debug level.
 */
public final class MalformedPacketLog {

    private static final RateLimiter<String> LIMITER = new RateLimiter<>(3, 10_000L);

    private MalformedPacketLog() {}

    public static void decodeFailure(String direction, CommonId id, Throwable failure) {
        if (!LIMITER.tryAcquire("fail:" + direction + ":" + id)) return;
        BuildscapeCommon.LOGGER.warn("Failed to decode or handle {} packet {}: {}", direction, id, failure);
        BuildscapeCommon.LOGGER.debug("Packet failure detail", failure);
    }

    public static void trailingBytes(CommonId id, int unread) {
        if (!LIMITER.tryAcquire("trail:" + id)) return;
        BuildscapeCommon.LOGGER.warn("Rejected packet {}: {} trailing unread bytes", id, unread);
    }
}
