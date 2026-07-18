package tuan.dao.project.claim;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tuan.dao.project.campaign.Campaign;
import tuan.dao.project.campaign.CampaignRepository;
import tuan.dao.project.campaign.CampaignStatus;
import tuan.dao.project.shared.redis.RedisKeyHelper;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimProcessorService {

    private final CampaignRepository campaignRepository;
    private final ClaimTransactionService claimTransactionService;
    private final RedisTemplate<String, String> redisTemplate;

    @Scheduled(fixedDelayString = "${app.claim.processor-delay-ms}")
    public void processQueues() {
        List<Campaign> activeCampaigns = campaignRepository.findAllByStatus(CampaignStatus.ACTIVE);
        for (Campaign campaign : activeCampaigns) {
            drainQueue(campaign.getId());
        }
    }

    private void drainQueue(UUID campaignId) {
        String queueKey = RedisKeyHelper.campaignQueue(campaignId);
        String remainingKey = RedisKeyHelper.campaignRemaining(campaignId);

        String claimIdStr;
        while ((claimIdStr = popHighestPriority(queueKey)) != null) {
            UUID claimId = UUID.fromString(claimIdStr);
            claimTransactionService.processOneClaim(campaignId, claimId, remainingKey);
        }
    }

    private String popHighestPriority(String queueKey) {
        Set<String> result = redisTemplate.opsForZSet().reverseRange(queueKey, 0, 0);
        if (result == null || result.isEmpty()) return null;
        String claimId = result.iterator().next();
        Long removed = redisTemplate.opsForZSet().remove(queueKey, claimId);
        return removed != null && removed > 0 ? claimId : null;
    }
}
