package com.rizki.aibackend.exception;

import com.rizki.aibackend.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ConversationNotFoundException.class)
    ResponseEntity<ApiErrorResponse> handleConversationNotFound(
            ConversationNotFoundException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidConversationException.class)
    ResponseEntity<ApiErrorResponse> handleInvalidConversation(
            InvalidConversationException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "INVALID_CONVERSATION", exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidMessageException.class)
    ResponseEntity<ApiErrorResponse> handleInvalidMessage(
            InvalidMessageException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "INVALID_MESSAGE", exception.getMessage(), request);
    }

    @ExceptionHandler(AiProviderRateLimitException.class)
    ResponseEntity<ApiErrorResponse> handleProviderRateLimit(
            AiProviderRateLimitException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.TOO_MANY_REQUESTS, exception.getErrorCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(AiProviderTimeoutException.class)
    ResponseEntity<ApiErrorResponse> handleProviderTimeout(
            AiProviderTimeoutException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.GATEWAY_TIMEOUT, exception.getErrorCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(AiProviderAuthenticationException.class)
    ResponseEntity<ApiErrorResponse> handleProviderAuthentication(
            AiProviderAuthenticationException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.BAD_GATEWAY, exception.getErrorCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(AiProviderUnavailableException.class)
    ResponseEntity<ApiErrorResponse> handleProviderUnavailable(
            AiProviderUnavailableException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.SERVICE_UNAVAILABLE, exception.getErrorCode(), exception.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiErrorResponse> handleUnreadableMessage(
            HttpMessageNotReadableException exception,
            HttpServletRequest request
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Request body is invalid", request);
    }

    private ResponseEntity<ApiErrorResponse> buildError(
            HttpStatus status,
            String errorCode,
            String message,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(status)
                .body(new ApiErrorResponse(
                        Instant.now(),
                        status.value(),
                        errorCode,
                        message,
                        request.getRequestURI()
                ));
    }
}
