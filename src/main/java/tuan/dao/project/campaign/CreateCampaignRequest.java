package tuan.dao.project.campaign;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Request body to create a new voucher campaign")
public record CreateCampaignRequest(
        @Schema(description = "Unique campaign name", example = "BLACK_FRIDAY")
        @NotBlank(message = "name is required")
        String name,

        @Schema(description = "Maximum number of vouchers to issue", example = "5000")
        @NotNull(message = "totalCapacity is required")
        @Min(value = 1, message = "totalCapacity must be at least 1")
        Integer totalCapacity
) {}
