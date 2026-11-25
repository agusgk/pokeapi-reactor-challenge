package com.betwarrior.trainer.infrastructure.web;

import com.betwarrior.trainer.application.port.out.CatalogUnavailableException;
import com.betwarrior.trainer.application.port.out.ConcurrentUpdateException;
import com.betwarrior.trainer.domain.exception.DomainException;
import com.betwarrior.trainer.domain.exception.PokemonNotFoundException;
import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.exception.StorageConflictException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.result.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final String RETRY_AFTER_SECONDS = "5";

    @ExceptionHandler
    ProblemDetail handle(RuleViolationException violation) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, violation);
    }

    @ExceptionHandler
    ProblemDetail handle(StorageConflictException conflict) {
        return problem(HttpStatus.CONFLICT, conflict);
    }

    @ExceptionHandler
    ProblemDetail handle(PokemonNotFoundException notFound) {
        return problem(HttpStatus.NOT_FOUND, notFound);
    }

    @ExceptionHandler
    ProblemDetail handle(ConcurrentUpdateException conflict) {
        return problem(HttpStatus.CONFLICT, "CONCURRENT_UPDATE", conflict.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> handle(CatalogUnavailableException unavailable) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS)
                .body(problem(HttpStatus.SERVICE_UNAVAILABLE, "CATALOG_UNAVAILABLE", unavailable.getMessage()));
    }

    @ExceptionHandler
    ProblemDetail handle(Exception unexpected) {
        LOG.error("Unexpected error", unexpected);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "UNEXPECTED_ERROR", "An unexpected error occurred");
    }

    @Override
    protected Mono<ResponseEntity<Object>> handleWebExchangeBindException(WebExchangeBindException invalid,
            HttpHeaders headers, HttpStatusCode status, ServerWebExchange exchange) {
        ProblemDetail problem = invalid.getBody();
        problem.setProperty("errors", invalid.getAllErrors().stream().map(MalformedField::from).toList());
        return handleExceptionInternal(invalid, problem, headers, status, exchange);
    }

    @Override
    protected Mono<ResponseEntity<Object>> createResponseEntity(Object body, HttpHeaders headers,
            HttpStatusCode status, ServerWebExchange exchange) {
        if (body instanceof ProblemDetail problem && status.value() == HttpStatus.BAD_REQUEST.value()) {
            problem.setProperty("code", "MALFORMED_REQUEST");
        }
        return super.createResponseEntity(body, headers, status, exchange);
    }

    private static ProblemDetail problem(HttpStatus status, DomainException exception) {
        return problem(status, exception.code(), exception.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }

    private record MalformedField(String field, String message) {

        static MalformedField from(ObjectError error) {
            String field = error instanceof FieldError fieldError ? fieldError.getField() : error.getObjectName();
            return new MalformedField(field, error.getDefaultMessage());
        }
    }
}
