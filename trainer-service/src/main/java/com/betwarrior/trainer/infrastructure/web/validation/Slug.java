package com.betwarrior.trainer.infrastructure.web.validation;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.TYPE_USE;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Names used by PokeAPI in its urls, such as "mr-mime". */
@Pattern(regexp = "[A-Za-z0-9-]{1,100}")
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({FIELD, TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface Slug {

    String message() default "{validation.slug}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
