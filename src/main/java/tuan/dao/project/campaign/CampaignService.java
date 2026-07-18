package tuan.dao.project.campaign;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tuan.dao.project.shared.exception.CampaignNameConflictException;
import tuan.dao.project.shared.exception.CampaignNotFoundException;
import tuan.dao.project.shared.redis.RedisKeyHelper;
import tuan.dao.project.voucher.Voucher;
import tuan.dao.project.voucher.VoucherRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CampaignService {

    private final CampaignRepository campaignRepository;
    private final VoucherRepository voucherRepository;
    private final RedisTemplate<String, String> redisTemplate;

    @Transactional
    public Campaign createCampaign(String name, int totalCapacity) {
        if (campaignRepository.existsByName(name)) {
            throw new CampaignNameConflictException("Campaign with name '" + name + "' already exists");
        }

        Campaign campaign = new Campaign(name, totalCapacity);
        campaign = campaignRepository.save(campaign);

        List<Voucher> vouchers = new ArrayList<>(totalCapacity);
        for (int i = 0; i < totalCapacity; i++) {
            vouchers.add(new Voucher("VOUCHER-" + UUID.randomUUID(), campaign));
        }
        voucherRepository.saveAll(vouchers);

        redisTemplate.opsForValue().set(
                RedisKeyHelper.campaignRemaining(campaign.getId()),
                String.valueOf(totalCapacity)
        );

        return campaign;
    }

    @Transactional(readOnly = true)
    public Campaign getById(UUID id) {
        return campaignRepository.findById(id)
                .orElseThrow(() -> new CampaignNotFoundException("Campaign not found: " + id));
    }
}
