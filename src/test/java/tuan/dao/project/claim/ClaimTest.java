package tuan.dao.project.claim;

import org.junit.jupiter.api.Test;
import tuan.dao.project.campaign.Campaign;
import tuan.dao.project.user.User;
import tuan.dao.project.voucher.Voucher;

import static org.assertj.core.api.Assertions.*;

class ClaimTest {

    @Test
    void approve_setsApprovedStatusAndVoucher() {
        Campaign campaign = new Campaign("TEST", 10);
        User user = new User("Alice", 500);
        Voucher voucher = new Voucher("VOUCHER-123", campaign);
        Claim claim = new Claim(user, campaign);

        claim.approve(voucher);

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.APPROVED);
        assertThat(claim.getVoucher()).isEqualTo(voucher);
        assertThat(claim.getProcessedAt()).isNotNull();
    }

    @Test
    void reject_setsRejectedStatusAndReason() {
        Campaign campaign = new Campaign("TEST", 10);
        User user = new User("Bob", 100);
        Claim claim = new Claim(user, campaign);

        claim.reject("Campaign capacity exceeded");

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.REJECTED);
        assertThat(claim.getReason()).isEqualTo("Campaign capacity exceeded");
        assertThat(claim.getProcessedAt()).isNotNull();
    }

    @Test
    void approve_throwsWhenAlreadyProcessed() {
        Campaign campaign = new Campaign("TEST", 10);
        User user = new User("Alice", 500);
        Voucher voucher = new Voucher("VOUCHER-123", campaign);
        Claim claim = new Claim(user, campaign);
        claim.approve(voucher);

        assertThatThrownBy(() -> claim.approve(voucher))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void newClaim_isPending() {
        Campaign campaign = new Campaign("TEST", 10);
        User user = new User("Alice", 500);
        Claim claim = new Claim(user, campaign);

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.PENDING);
        assertThat(claim.getVoucher()).isNull();
    }
}
