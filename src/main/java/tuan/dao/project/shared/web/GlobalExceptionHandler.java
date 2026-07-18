package tuan.dao.project.shared.web;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tuan.dao.project.shared.exception.*;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResult<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .findFirst()
                .orElse("Invalid request");
        return ResponseEntity.badRequest().body(ApiResult.error(message));
    }

    @ExceptionHandler({CampaignNotFoundException.class, UserNotFoundException.class})
    public ResponseEntity<ApiResult<Void>> handleNotFound(DomainException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResult.error(ex.getMessage()));
    }

    @ExceptionHandler(CampaignNameConflictException.class)
    public ResponseEntity<ApiResult<Void>> handleConflict(DomainException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResult.error(ex.getMessage()));
    }

    @ExceptionHandler(DuplicateClaimException.class)
    public ResponseEntity<ApiResult<Void>> handleDuplicateClaim(DomainException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResult.error(ex.getMessage()));
    }

    @ExceptionHandler(CampaignNotActiveException.class)
    public ResponseEntity<ApiResult<Void>> handleCampaignNotActive(DomainException ex) {
        return ResponseEntity.status(HttpStatus.GONE).body(ApiResult.error(ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResult<Void>> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.internalServerError().body(ApiResult.error("Internal server error"));
    }
}
