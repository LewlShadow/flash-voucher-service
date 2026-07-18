package tuan.dao.project.claim;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ClaimRepository extends JpaRepository<Claim, UUID> {
    boolean existsByUserIdAndCampaignId(UUID userId, UUID campaignId);
}
