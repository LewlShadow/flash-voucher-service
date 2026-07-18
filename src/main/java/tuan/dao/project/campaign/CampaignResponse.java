package tuan.dao.project.campaign;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Campaign details response")
public record CampaignResponse(
        @Schema(description = "Unique campaign ID", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        UUID id,

        @Schema(description = "Campaign name", example = "BLACK_FRIDAY")
        String name,

        @Schema(description = "Maximum number of vouchers", example = "5000")
        int totalCapacity,

        @Schema(description = "Number of vouchers claimed so far", example = "123")
        int claimedCount,

        @Schema(description = "Campaign status — ENDED when all vouchers are claimed", example = "ACTIVE")
        CampaignStatus status,

        @Schema(description = "Creation timestamp")
        Instant createdAt
) {
    public static CampaignResponse from(Campaign campaign) {
        return new CampaignResponse(
                campaign.getId(),
                campaign.getName(),
                campaign.getTotalCapacity(),
                campaign.getClaimedCount(),
                campaign.getStatus(),
                campaign.getCreatedAt()
        );
    }
}
