package tuan.dao.project.shared.redis;

import java.util.UUID;

public final class RedisKeyHelper {

    private RedisKeyHelper() {}

    public static String campaignQueue(UUID campaignId) {
        return "campaign:" + campaignId + ":queue";
    }

    public static String campaignRemaining(UUID campaignId) {
        return "campaign:" + campaignId + ":remaining";
    }

    public static String campaignClaimedUsers(UUID campaignId) {
        return "campaign:" + campaignId + ":claimed_users";
    }
}
