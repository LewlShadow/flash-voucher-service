package tuan.dao.project.claim;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import tuan.dao.project.campaign.Campaign;
import tuan.dao.project.user.User;
import tuan.dao.project.voucher.Voucher;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "claims")
@Getter
@NoArgsConstructor
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private Campaign campaign;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voucher_id")
    private Voucher voucher;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClaimStatus status;

    private String reason;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant processedAt;

    public Claim(User user, Campaign campaign) {
        this.user = user;
        this.campaign = campaign;
        this.status = ClaimStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void approve(Voucher voucher) {
        if (this.status != ClaimStatus.PENDING) {
            throw new IllegalStateException("Cannot approve claim in status: " + this.status);
        }
        this.voucher = voucher;
        this.status = ClaimStatus.APPROVED;
        this.processedAt = Instant.now();
    }

    public void reject(String reason) {
        if (this.status != ClaimStatus.PENDING) {
            throw new IllegalStateException("Cannot reject claim in status: " + this.status);
        }
        this.status = ClaimStatus.REJECTED;
        this.reason = reason;
        this.processedAt = Instant.now();
    }
}
