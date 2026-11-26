package com.betwarrior.trainer.infrastructure.web.error;

import com.betwarrior.trainer.domain.exception.ErrorMessages;
import com.betwarrior.trainer.application.exception.CatalogUnavailableException;
import com.betwarrior.trainer.application.exception.ConcurrentUpdateException;
import com.betwarrior.trainer.domain.exception.DomainException;
import com.betwarrior.trainer.domain.exception.PokemonNotFoundException;
import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.exception.StorageConflictException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.reactive.result.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final String RETRY_AFTER_SECONDS = "5";

    private final MessageSource messages;

    ApiExceptionHandler(MessageSource messages) {
        this.messages = messages;
        setMessageSource(messages);
    }

    @ExceptionHandler
    ProblemDetail handle(RuleViolationException violation, ServerWebExchange exchange) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, violation, exchange);
    }

    @ExceptionHandler
    ProblemDetail handle(StorageConflictException conflict, ServerWebExchange exchange) {
        return problem(HttpStatus.CONFLICT, conflict, exchange);
    }

    @ExceptionHandler
    ProblemDetail handle(PokemonNotFoundException notFound, ServerWebExchange exchange) {
        return problem(HttpStatus.NOT_FOUND, notFound, exchange);
    }

    @ExceptionHandler
    ProblemDetail handle(ConcurrentUpdateException conflict, ServerWebExchange exchange) {
        return problem(HttpStatus.CONFLICT, "CONCURRENT_UPDATE",
                message(ConcurrentUpdateException.MESSAGE_KEY, exchange));
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> handle(CatalogUnavailableException unavailable, ServerWebExchange exchange) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS)
                .body(problem(HttpStatus.SERVICE_UNAVAILABLE, "CATALOG_UNAVAILABLE",
                        message(CatalogUnavailableException.MESSAGE_KEY, exchange)));
    }

    @ExceptionHandler
    ProblemDetail handle(Exception unexpected, ServerWebExchange exchange) {
        LOG.error(ErrorMessages.text("log.unexpected-error"), unexpected);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "UNEXPECTED_ERROR", message("error.unexpected", exchange));
    }

    @Override
    protected Mono<ResponseEntity<Object>> handleWebExchangeBindException(WebExchangeBindException invalid,
            HttpHeaders headers, HttpStatusCode status, ServerWebExchange exchange) {
        ProblemDetail problem = invalid.updateAndGetBody(messages, localeOf(exchange));
        problem.setProperty("errors", invalid.getAllErrors().stream().map(MalformedField::from).toList());
        return handleExceptionInternal(invalid, problem, headers, status, exchange);
    }

    @Override
    protected Mono<ResponseEntity<Object>> handleServerWebInputException(ServerWebInputException invalid,
            HttpHeaders headers, HttpStatusCode status, ServerWebExchange exchange) {
        ProblemDetail problem = invalid.updateAndGetBody(messages, localeOf(exchange));
        malformedFieldOf(invalid, exchange).ifPresent(field -> problem.setProperty("errors", List.of(field)));
        return handleExceptionInternal(invalid, problem, headers, status, exchange);
    }

    @Override
    protected Mono<ResponseEntity<Object>> handleHandlerMethodValidationException(
            HandlerMethodValidationException invalid, HttpHeaders headers, HttpStatusCode status,
            ServerWebExchange exchange) {
        ProblemDetail problem = invalid.updateAndGetBody(messages, localeOf(exchange));
        problem.setProperty("errors", invalid.getParameterValidationResults().stream()
                .flatMap(MalformedField::from)
                .toList());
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

    private ProblemDetail problem(HttpStatus status, DomainException exception, ServerWebExchange exchange) {
        return problem(status, exception.code(),
                messages.getMessage(exception.messageKey(), exception.arguments(), localeOf(exchange)));
    }

    private String message(String key, ServerWebExchange exchange, Object... arguments) {
        return messages.getMessage(key, arguments, localeOf(exchange));
    }

    /** Empty when the body is not even valid JSON, because there is no field to blame. */
    private Optional<MalformedField> malformedFieldOf(ServerWebInputException invalid, ServerWebExchange exchange) {
        Optional<JsonMappingException> mapping = MalformedField.mappingCauseOf(invalid);
        if (mapping.isPresent()) {
            return mapping.map(cause -> new MalformedField(MalformedField.pathOf(cause), messageOf(cause, exchange)));
        }
        return Optional.ofNullable(invalid.getMethodParameter())
                .filter(parameter -> !parameter.hasParameterAnnotation(RequestBody.class))
                .map(parameter -> new MalformedField(parameter.getParameterName(),
                        message("error.field.invalid-value", exchange)));
    }

    private String messageOf(JsonMappingException mapping, ServerWebExchange exchange) {
        if (mapping instanceof InvalidFormatException invalid && invalid.getTargetType().isEnum()) {
            return message("error.field.one-of", exchange, Arrays.toString(invalid.getTargetType().getEnumConstants()));
        }
        return message("error.field.invalid-value", exchange);
    }

    private static Locale localeOf(ServerWebExchange exchange) {
        return exchange.getLocaleContext().getLocale();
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

        static Stream<MalformedField> from(ParameterValidationResult result) {
            String parameter = result.getMethodParameter().getParameterName();
            return result.getResolvableErrors().stream()
                    .map(error -> new MalformedField(parameter, error.getDefaultMessage()));
        }

        static Optional<JsonMappingException> mappingCauseOf(Throwable failure) {
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (cause instanceof JsonMappingException mapping && !mapping.getPath().isEmpty()) {
                    return Optional.of(mapping);
                }
            }
            return Optional.empty();
        }

        static String pathOf(JsonMappingException mapping) {
            StringBuilder path = new StringBuilder();
            for (JsonMappingException.Reference reference : mapping.getPath()) {
                if (reference.getFieldName() != null) {
                    path.append(path.isEmpty() ? "" : ".").append(reference.getFieldName());
                } else {
                    path.append('[').append(reference.getIndex()).append(']');
                }
            }
            return path.toString();
        }
    }
}
