package tuan.dao.project.claim;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tuan.dao.project.campaign.CampaignRepository;
import tuan.dao.project.shared.redis.RedisKeyHelper;
import tuan.dao.project.voucher.Voucher;
import tuan.dao.project.voucher.VoucherRepository;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimTransactionService {

    private final ClaimRepository claimRepository;
    private final CampaignRepository campaignRepository;
    private final VoucherRepository voucherRepository;
    private final RedisTemplate<String, String> redisTemplate;

    @Transactional
    public void processOneClaim(UUID campaignId, UUID claimId, String remainingKey) {
        Long remaining = redisTemplate.opsForValue().decrement(remainingKey);
        if (remaining == null || remaining < 0) {
            redisTemplate.opsForValue().increment(remainingKey);
            rejectClaim(claimId, "Campaign capacity exceeded");
            return;
        }

        Claim claim = claimRepository.findById(claimId).orElse(null);
        if (claim == null) {
            redisTemplate.opsForValue().increment(remainingKey);
            return;
        }

        Voucher voucher = voucherRepository.findFirstAvailableByCampaignId(campaignId).orElse(null);
        if (voucher == null) {
            redisTemplate.opsForValue().increment(remainingKey);
            rejectClaim(claimId, "No vouchers available");
            return;
        }

        voucher.claim();
        claim.approve(voucher);

        voucherRepository.save(voucher);
        claimRepository.save(claim);

        campaignRepository.findById(campaignId).ifPresent(campaign -> {
            campaign.incrementClaimedCount();
            campaignRepository.save(campaign);
        });
    }

    private void rejectClaim(UUID claimId, String reason) {
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.reject(reason);
            claimRepository.save(claim);
        });
    }
}
