package tuan.dao.project.claim;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Schema(description = "Request body to submit a voucher claim")
public record ClaimRequest(
        @Schema(description = "ID of the user submitting the claim", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        @NotNull(message = "userId is required")
        UUID userId,

        @Schema(description = "ID of the campaign to claim from", example = "b2c3d4e5-f6a7-8901-bcde-f12345678901")
        @NotNull(message = "campaignId is required")
        UUID campaignId
) {}
