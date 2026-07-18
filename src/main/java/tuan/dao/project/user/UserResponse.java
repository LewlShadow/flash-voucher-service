package tuan.dao.project.user;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "User details response")
public record UserResponse(
        @Schema(description = "Unique user ID", example = "u1v2w3x4-y5z6-7890-abcd-ef1234567890")
        UUID id,

        @Schema(description = "User display name", example = "Alice")
        String name,

        @Schema(description = "Loyalty points score", example = "850")
        int loyaltyPoints,

        @Schema(description = "Creation timestamp")
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getLoyaltyPoints(),
                user.getCreatedAt()
        );
    }
}
