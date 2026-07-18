package tuan.dao.project.campaign;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import tuan.dao.project.shared.exception.CampaignNotActiveException;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "campaigns")
@Getter
@NoArgsConstructor
public class Campaign {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private int totalCapacity;

    @Column(nullable = false)
    private int claimedCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CampaignStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public Campaign(String name, int totalCapacity) {
        this.name = name;
        this.totalCapacity = totalCapacity;
        this.claimedCount = 0;
        this.status = CampaignStatus.ACTIVE;
        this.createdAt = Instant.now();
    }

    public void assertClaimable() {
        if (this.status != CampaignStatus.ACTIVE) {
            throw new CampaignNotActiveException("Campaign '" + name + "' is not active");
        }
    }

    public void incrementClaimedCount() {
        this.claimedCount++;
        if (this.claimedCount >= this.totalCapacity) {
            this.status = CampaignStatus.ENDED;
        }
    }
}
