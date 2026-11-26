package com.betwarrior.trainer.infrastructure.web.dto;

import static java.lang.annotation.ElementType.TYPE;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** A slot only makes sense when moving to the team. The violation is reported on the {@code slot} field. */
@Constraint(validatedBy = SlotOnlyInTeam.Validator.class)
@Target(TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface SlotOnlyInTeam {

    String message() default "{validation.slot-only-in-team}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<SlotOnlyInTeam, MoveRequest> {

        @Override
        public boolean isValid(MoveRequest request, ConstraintValidatorContext context) {
            if (request.slot() == null || request.location() != LocationType.BOX) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("slot")
                    .addConstraintViolation();
            return false;
        }
    }
}
