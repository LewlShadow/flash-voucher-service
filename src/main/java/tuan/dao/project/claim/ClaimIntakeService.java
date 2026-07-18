package tuan.dao.project.claim;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tuan.dao.project.campaign.Campaign;
import tuan.dao.project.campaign.CampaignService;
import tuan.dao.project.shared.exception.DuplicateClaimException;
import tuan.dao.project.shared.redis.RedisKeyHelper;
import tuan.dao.project.user.User;
import tuan.dao.project.user.UserService;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClaimIntakeService {

    private final ClaimRepository claimRepository;
    private final CampaignService campaignService;
    private final UserService userService;
    private final RedisTemplate<String, String> redisTemplate;

    @Transactional
    public Claim submitClaim(UUID userId, UUID campaignId) {
        User user = userService.getById(userId);
        Campaign campaign = campaignService.getById(campaignId);

        campaign.assertClaimable();

        String claimedUsersKey = RedisKeyHelper.campaignClaimedUsers(campaignId);
        Boolean isNew = redisTemplate.opsForSet().add(claimedUsersKey, userId.toString()) == 1L;
        if (!isNew) {
            throw new DuplicateClaimException(
                    "User " + userId + " has already claimed or is pending for campaign " + campaignId);
        }

        // DB-level idempotency guard as a safety net
        if (claimRepository.existsByUserIdAndCampaignId(userId, campaignId)) {
            redisTemplate.opsForSet().remove(claimedUsersKey, userId.toString());
            throw new DuplicateClaimException(
                    "User " + userId + " has already claimed or is pending for campaign " + campaignId);
        }

        Claim claim = claimRepository.save(new Claim(user, campaign));

        redisTemplate.opsForZSet().add(
                RedisKeyHelper.campaignQueue(campaignId),
                claim.getId().toString(),
                user.getLoyaltyPoints()
        );

        return claim;
    }
}
