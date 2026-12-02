package com.nexuspay.fxp.pricing.exception;

import com.nexuspay.fxp.pricing.dto.ErrorResponse;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Errors of the quotes stand-in only (its catch-all must not swallow other controllers' errors). */
@RestControllerAdvice(basePackages = "com.nexuspay.fxp.pricing.controller")
public class QuoteExceptionHandler {

    @ExceptionHandler(QuoteException.class)
    public ResponseEntity<ErrorResponse> handleQuoteException(QuoteException ex) {
        ErrorResponse error = new ErrorResponse(
            ex.getErrorCode(),
            ex.getMessage(),
            Instant.now()
        );
        return new ResponseEntity<>(error, ex.getStatus());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        ErrorResponse error = new ErrorResponse(
            "MISSING_PARAMETER",
            "Required request parameter '" + ex.getParameterName() + "' is missing",
            Instant.now()
        );
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        ErrorResponse error = new ErrorResponse(
            "INVALID_PARAMETER",
            "Invalid value for parameter '" + ex.getName() + "'",
            Instant.now()
        );
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        ErrorResponse error = new ErrorResponse(
            "INVALID_PARAMETER",
            ex.getMessage(),
            Instant.now()
        );
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleGeneralException(Exception ex, jakarta.servlet.http.HttpServletRequest request) {
        if (request != null && request.getRequestURI() != null && request.getRequestURI().startsWith("/h2-console")) {
            return null;
        }
        if (ex.getClass().getSimpleName().equals("NoResourceFoundException")) {
            return ResponseEntity.notFound().build();
        }
        ErrorResponse error = new ErrorResponse(
            "INTERNAL_SERVER_ERROR",
            ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred",
            Instant.now()
        );
        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
