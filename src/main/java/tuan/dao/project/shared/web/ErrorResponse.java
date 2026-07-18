package tuan.dao.project.shared.web;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Error response")
public record ErrorResponse(
        @Schema(description = "Human-readable error message", example = "Missing or invalid fields")
        String error
) {}
