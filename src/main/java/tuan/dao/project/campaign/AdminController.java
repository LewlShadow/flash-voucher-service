package tuan.dao.project.campaign;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tuan.dao.project.shared.config.OpenApiConfig;
import tuan.dao.project.shared.web.ApiResult;
import tuan.dao.project.shared.web.ErrorResponse;
import tuan.dao.project.user.CreateUserRequest;
import tuan.dao.project.user.UserResponse;
import tuan.dao.project.user.UserService;

@Tag(name = "Admin", description = "Admin-only endpoints. Requires X-Admin-Key header.")
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.ADMIN_KEY_SCHEME)
public class AdminController {

    private final CampaignService campaignService;
    private final UserService userService;

    @Operation(
            summary = "Create a voucher campaign",
            description = "Creates a new campaign and pre-generates its voucher pool. Campaign names must be unique."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Campaign created successfully"),
            @ApiResponse(responseCode = "400", description = "Missing or invalid fields",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid X-Admin-Key",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Campaign name already exists",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/campaigns")
    public ResponseEntity<ApiResult<CampaignResponse>> createCampaign(
            @Valid @RequestBody CreateCampaignRequest request) {
        Campaign campaign = campaignService.createCampaign(request.name(), request.totalCapacity());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResult.ok(CampaignResponse.from(campaign)));
    }

    @Operation(
            summary = "Create a mock user",
            description = "Seeds a user with a loyalty points score used to prioritise simultaneous claims."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User created successfully"),
            @ApiResponse(responseCode = "400", description = "Missing or invalid fields",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid X-Admin-Key",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/users")
    public ResponseEntity<ApiResult<UserResponse>> createUser(
            @Valid @RequestBody CreateUserRequest request) {
        var user = userService.createUser(request.name(), request.loyaltyPoints());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResult.ok(UserResponse.from(user)));
    }
}
