package com.veeteq.addressbook.exception;

import com.veeteq.addressbook.integration.postcode.PostalCodeIntegrationException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.ConcurrentModificationException;
import java.util.Objects;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class.getSimpleName());

    @ExceptionHandler(ContactNotFoundException.class)
    public ProblemDetail handleContactNotFoundException(ContactNotFoundException exception) {
        var problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problemDetail.setTitle("Contact not found");
        problemDetail.setProperty("code", ErrorCode.CONTACT_NOT_FOUND);
        return problemDetail;
    }

    @ExceptionHandler(ConcurrentModificationException.class)
    public ProblemDetail handleConcurrentModificationException(ConcurrentModificationException exception) {
        var problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problemDetail.setTitle("Concurrent modification");
        problemDetail.setProperty("code", ErrorCode.CONCURRENT_MODIFICATION);
        return problemDetail;
    }

    @ExceptionHandler(ContactTypeChangeException.class)
    public ProblemDetail handleContactTypeChangeException(ContactTypeChangeException exception) {
        var problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problemDetail.setTitle("Contact type change not allowed");
        problemDetail.setProperty("code", ErrorCode.CONTACT_TYPE_CHANGE_NOT_ALLOWED);
        return problemDetail;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        var errors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(FieldError::getField,
                        fieldError -> Objects.requireNonNullElse(fieldError.getDefaultMessage(),"Invalid value"), (first, second) -> first));

        var problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Request validation failed");
        problemDetail.setTitle("Validation failed");
        problemDetail.setProperty("errors", errors);
        problemDetail.setProperty("code", ErrorCode.VALIDATION_FAILED);

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .headers(headers)
                .body(problemDetail);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        var problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Request body could not be read");
        problemDetail.setTitle("Invalid request body");
        problemDetail.setProperty("code", ErrorCode.INVALID_REQUEST_BODY);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .headers(headers)
                .body(problemDetail);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleException(Exception exception) {
        LOGGER.error("Unhandled exception", exception);

        var problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,"An unexpected error occurred");
        problemDetail.setTitle("Internal server error");
        problemDetail.setProperty("code", ErrorCode.INTERNAL_SERVER_ERROR);
        return problemDetail;
    }

    @ExceptionHandler(PostalCodeIntegrationException.class)
    public ResponseEntity<ProblemDetail> handlePostalCodeIntegrationException(PostalCodeIntegrationException exc, HttpServletRequest request) {
        HttpStatus status = switch (exc.getCode()) {
            case "POSTAL_CODE_QUOTA_EXCEEDED",
                 "POSTAL_CODE_RATE_LIMITED" -> HttpStatus.SERVICE_UNAVAILABLE;
            case "POSTAL_CODE_TIMEOUT" -> HttpStatus.GATEWAY_TIMEOUT;
            default -> HttpStatus.BAD_GATEWAY;
        };

        ProblemDetail problem = ProblemDetail.forStatus(status);
        problem.setTitle("Postal code lookup unavailable");
        problem.setDetail(getPostalCodeErrorMessage(exc.getCode()));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("code", exc.getCode());

        LOGGER.error("Postal code integration failed: code={}, status={}, path={}", exc.getCode(), status.value(), request.getRequestURI(), exc);

        return ResponseEntity
                .status(status)
                .body(problem);
    }

    @ExceptionHandler(ContactConstraintException.class)
    public ProblemDetail handleContactInUseException(ContactConstraintException exception) {

        var problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problemDetail.setTitle("Contact cannot be deleted");
        problemDetail.setProperty("code", ErrorCode.CONTACT_CONSTRAINT_VIOLATION);
        return problemDetail;
    }

    private String getPostalCodeErrorMessage(String code) {
        return switch (code) {
            case "POSTAL_CODE_QUOTA_EXCEEDED" -> "Postal code lookup is temporarily unavailable due to provider quota limits.";
            case "POSTAL_CODE_RATE_LIMITED" -> "Postal code lookup is temporarily unavailable due to provider rate limits.";
            case "POSTAL_CODE_PROVIDER_CONFLICT" -> "The postal code provider could not process the request.";
            case "POSTAL_CODE_TIMEOUT" -> "The postal code provider did not respond in time.";
            case "POSTAL_CODE_CONNECTION_ERROR" -> "Unable to connect to the postal code provider.";
            default -> "An unexpected error occurred while retrieving postal code data.";
        };
    }
}
