package com.hms.api.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandler.class);

    /** The one error shape the web and, later, the phone app read. */
    public record ApiError(String code, String field, String message) {
    }

    @ExceptionHandler
    ResponseEntity<ApiError> onApi(ApiException e) {
        return ResponseEntity.status(e.status()).body(new ApiError(e.code(), e.field(), e.getMessage()));
    }

    @ExceptionHandler
    ResponseEntity<ApiError> onInvalid(MethodArgumentNotValidException e) {
        var error = e.getBindingResult().getFieldError();
        return ResponseEntity.badRequest().body(error == null
                ? new ApiError("invalid", null, "Të dhënat nuk janë të sakta.")
                : new ApiError("invalid", error.getField(), error.getDefaultMessage()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> onUnreadable(Exception e) {
        return ResponseEntity.badRequest().body(new ApiError("invalid", null, "Të dhënat nuk janë të sakta."));
    }

    @ExceptionHandler
    ResponseEntity<ApiError> onOther(Exception e) {
        if (e instanceof ErrorResponse known) {
            return ResponseEntity.status(known.getStatusCode())
                    .body(new ApiError("http_" + known.getStatusCode().value(), null, "Kërkesa nuk u pranua."));
        }
        log.error("Unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("server", null, "Diçka nuk shkoi. Provo përsëri."));
    }
}
