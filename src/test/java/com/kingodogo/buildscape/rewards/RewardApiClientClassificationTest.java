package com.kingodogo.buildscape.rewards;

import com.kingodogo.buildscape.rewards.RewardApiClient.UnlocksResult;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** How /unlocks answers are classified: success, the API's own refusal, or an outage. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class RewardApiClientClassificationTest {

    private static void assertRefusal(UnlocksResult result) {
        assertFalse(result.ok());
        assertFalse(result.outage(), "expected a refusal, got an outage");
    }

    private static void assertOutage(UnlocksResult result) {
        assertFalse(result.ok());
        assertTrue(result.outage(), "expected an outage, got a refusal");
    }

    @Test
    void successfulAnswerCarriesUnlocksAndVersion() {
        UnlocksResult ok = RewardApiClient.classifyUnlocksResponse(200,
                "{\"ok\":true,\"unlocks\":[\"decor_test_1\"],\"devUnlocks\":[],\"isDev\":false,\"stateVersion\":\"v3\"}");
        assertTrue(ok.ok());
        assertFalse(ok.outage());
        assertTrue(ok.unlocks().contains("decor_test_1"));
        assertEquals("v3", ok.stateVersion());
    }

    @Test
    void apiJsonRefusalsAreRefusals() {
        assertRefusal(RewardApiClient.classifyUnlocksResponse(200, "{\"ok\":false,\"error\":\"Unknown player\"}"));
        assertRefusal(RewardApiClient.classifyUnlocksResponse(400,
                "{\"ok\":false,\"code\":\"INVALID_USERNAME\",\"error\":\"Bad name\"}"));
        assertRefusal(RewardApiClient.classifyUnlocksResponse(403, "{\"code\":\"FORBIDDEN\"}"));
        assertRefusal(RewardApiClient.classifyUnlocksResponse(404, "{\"ok\":false}"));
        UnlocksResult coded = RewardApiClient.classifyUnlocksResponse(403, "{\"ok\":false,\"code\":\"BANNED\"}");
        assertEquals("BANNED", coded.errorCode());
    }

    @Test
    void apiBodyCodesThatLookLikeOutageCodesAreStillRefusals() {
        // The outage flag is set by the client, never read from the body's code.
        assertRefusal(RewardApiClient.classifyUnlocksResponse(403, "{\"ok\":false,\"code\":\"OFFLINE\"}"));
        assertRefusal(RewardApiClient.classifyUnlocksResponse(400, "{\"ok\":false,\"code\":\"RATE_LIMITED\"}"));
    }

    @Test
    void cdnPagesTimeoutsRateLimitsServerErrorsAndBadBodiesAreOutages() {
        assertOutage(RewardApiClient.classifyUnlocksResponse(403, "<html><body>Forbidden</body></html>"));
        assertOutage(RewardApiClient.classifyUnlocksResponse(404, "<!DOCTYPE html><title>Not Found</title>"));
        assertOutage(RewardApiClient.classifyUnlocksResponse(408, "{\"ok\":false,\"code\":\"TIMEOUT\"}"));
        UnlocksResult limited = RewardApiClient.classifyUnlocksResponse(429, "{\"ok\":false,\"code\":\"SLOW_DOWN\"}");
        assertOutage(limited);
        assertEquals(RewardApiClient.ERROR_RATE_LIMITED, limited.errorCode());
        assertOutage(RewardApiClient.classifyUnlocksResponse(500, "{\"ok\":false,\"code\":\"INTERNAL\"}"));
        assertOutage(RewardApiClient.classifyUnlocksResponse(503, ""));
        assertOutage(RewardApiClient.classifyUnlocksResponse(200, "{not json"));
        assertOutage(RewardApiClient.classifyUnlocksResponse(200, "[1,2,3]"));
        assertOutage(RewardApiClient.classifyUnlocksResponse(200, null));
        assertOutage(RewardApiClient.classifyUnlocksResponse(302, "{\"ok\":false,\"code\":\"MOVED\"}"));
    }

    @Test
    void networkErrorsAreOutages() {
        UnlocksResult failure = RewardApiClient.networkFailure("Connection refused");
        assertOutage(failure);
        assertEquals(RewardApiClient.ERROR_OFFLINE, failure.errorCode());
    }

    @Test
    void insecureUrlIsARefusal() {
        String key = "buildscape.codes.apiUrl";
        String before = System.getProperty(key);
        System.setProperty(key, "http://rewards.example.invalid");
        try {
            UnlocksResult result = RewardApiClient.getInstance()
                    .fetchUnlocks(UUID.randomUUID(), "Player").join();
            assertRefusal(result);
            assertEquals("INSECURE_URL", result.errorCode());
        } finally {
            if (before == null) {
                System.clearProperty(key);
            } else {
                System.setProperty(key, before);
            }
        }
    }
}
