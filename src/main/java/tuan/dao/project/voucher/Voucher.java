package tuan.dao.project.voucher;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import tuan.dao.project.campaign.Campaign;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "vouchers")
@Getter
@NoArgsConstructor
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private Campaign campaign;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VoucherStatus status;

    private Instant claimedAt;

    public Voucher(String code, Campaign campaign) {
        this.code = code;
        this.campaign = campaign;
        this.status = VoucherStatus.AVAILABLE;
    }

    public void claim() {
        if (this.status != VoucherStatus.AVAILABLE) {
            throw new IllegalStateException("Voucher " + code + " is already claimed");
        }
        this.status = VoucherStatus.CLAIMED;
        this.claimedAt = Instant.now();
    }
}
