package tuan.dao.project.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Request body to create a mock user")
public record CreateUserRequest(
        @Schema(description = "User display name", example = "Alice")
        @NotBlank(message = "name is required")
        String name,

        @Schema(description = "Loyalty points score — higher value = higher priority during simultaneous claims", example = "850")
        @NotNull(message = "loyaltyPoints is required")
        @Min(value = 0, message = "loyaltyPoints must be non-negative")
        Integer loyaltyPoints
) {}
