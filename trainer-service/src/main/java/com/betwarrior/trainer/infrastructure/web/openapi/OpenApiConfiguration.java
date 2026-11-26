package com.betwarrior.trainer.infrastructure.web.openapi;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import com.betwarrior.trainer.domain.trainer.Trainer;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    private static final String PROBLEM_JSON = "application/problem+json";

    @Bean
    OpenAPI trainerApi() {
        return new OpenAPI().info(new Info()
                .title("Trainer service")
                .version("v1")
                .description("Captures, stores and evolves the pokemon of a trainer"));
    }

    @Bean
    OperationCustomizer problemResponses() {
        return (operation, handler) -> {
            AnnotatedElementUtils.getMergedRepeatableAnnotations(handler.getMethod(), Problem.class)
                    .forEach(problem -> addResponse(operation, problem));
            return operation;
        };
    }

    private static void addResponse(Operation operation, Problem problem) {
        operation.getResponses().addApiResponse(String.valueOf(problem.status().value()), new ApiResponse()
                .description(problem.when())
                .content(new Content().addMediaType(PROBLEM_JSON,
                        new MediaType().schema(problemSchema()))));
    }

    private static Schema<?> problemSchema() {
        return new ObjectSchema()
                .addProperty("type", new StringSchema())
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema())
                .addProperty("instance", new StringSchema())
                .addProperty("code", new StringSchema().description("Stable identifier of the error"));
    }
}
