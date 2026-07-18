package tuan.dao.project.campaign;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CampaignRepository extends JpaRepository<Campaign, UUID> {
    Optional<Campaign> findByName(String name);
    boolean existsByName(String name);
    List<Campaign> findAllByStatus(CampaignStatus status);
}
