package tuan.dao.project.claim;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tuan.dao.project.shared.exception.CampaignNotFoundException;
import tuan.dao.project.shared.web.ApiResult;
import tuan.dao.project.shared.web.ErrorResponse;

import java.util.UUID;

@Tag(name = "Claims", description = "Voucher claiming endpoints. No authentication required.")
@RestController
@RequestMapping("/api/v1/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimIntakeService claimIntakeService;
    private final ClaimRepository claimRepository;

    @Operation(
            summary = "Submit a voucher claim",
            description = """
                    Enqueues a claim for processing. Returns immediately with `PENDING` status.

                    Claims are processed asynchronously — higher `loyaltyPoints` users are prioritised
                    when requests arrive simultaneously. Poll `GET /api/v1/claims/{claimId}` for the result.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Claim accepted and queued for processing"),
            @ApiResponse(responseCode = "400", description = "Missing or invalid fields",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User or campaign not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "User has already claimed for this campaign",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "410", description = "Campaign has ended — capacity exhausted",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<ApiResult<ClaimResponse>> submitClaim(
            @Valid @RequestBody ClaimRequest request) {
        Claim claim = claimIntakeService.submitClaim(request.userId(), request.campaignId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResult.ok(ClaimResponse.from(claim)));
    }

    @Operation(
            summary = "Get claim status",
            description = "Polls the result of a previously submitted claim. Status transitions: PENDING → APPROVED or REJECTED."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Claim found — check status field for result"),
            @ApiResponse(responseCode = "404", description = "Claim ID not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{claimId}")
    public ResponseEntity<ApiResult<ClaimResponse>> getClaimStatus(
            @Parameter(description = "The claimId returned from POST /api/v1/claims")
            @PathVariable UUID claimId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new CampaignNotFoundException("Claim not found: " + claimId));
        return ResponseEntity.ok(ApiResult.ok(ClaimResponse.from(claim)));
    }
}
