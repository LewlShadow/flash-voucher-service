package tuan.dao.project.claim;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Claim status response")
public record ClaimResponse(
        @Schema(description = "Unique claim ID — use this to poll status", example = "c3d4e5f6-a7b8-9012-cdef-123456789012")
        UUID claimId,

        @Schema(description = "Current claim status", example = "APPROVED")
        ClaimStatus status,

        @Schema(description = "Assigned voucher code — present only when status is APPROVED", example = "VOUCHER-7c91d4a2-3b8e-4f1c-b712-28230bcfe021")
        String voucherCode,

        @Schema(description = "Rejection reason — present only when status is REJECTED", example = "Campaign capacity exceeded")
        String reason,

        @Schema(description = "Timestamp when the claim was processed — null while PENDING")
        Instant processedAt
) {
    public static ClaimResponse from(Claim claim) {
        return new ClaimResponse(
                claim.getId(),
                claim.getStatus(),
                claim.getVoucher() != null ? claim.getVoucher().getCode() : null,
                claim.getReason(),
                claim.getProcessedAt()
        );
    }
}
