package tuan.dao.project.campaign;

import org.junit.jupiter.api.Test;
import tuan.dao.project.shared.exception.CampaignNotActiveException;

import static org.assertj.core.api.Assertions.*;

class CampaignTest {

    @Test
    void assertClaimable_throwsWhenEnded() {
        Campaign campaign = new Campaign("TEST", 1);
        campaign.incrementClaimedCount(); // fills capacity → sets ENDED

        assertThatThrownBy(campaign::assertClaimable)
                .isInstanceOf(CampaignNotActiveException.class);
    }

    @Test
    void incrementClaimedCount_endsWhenCapacityReached() {
        Campaign campaign = new Campaign("TEST", 2);

        campaign.incrementClaimedCount();
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ACTIVE);

        campaign.incrementClaimedCount();
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ENDED);
    }

    @Test
    void newCampaign_isActive() {
        Campaign campaign = new Campaign("FLASH_SALE", 100);

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ACTIVE);
        assertThat(campaign.getClaimedCount()).isZero();
    }
}
