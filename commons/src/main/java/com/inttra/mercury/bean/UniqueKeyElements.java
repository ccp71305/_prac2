package com.inttra.mercury.bean;


import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = UniqueKeyElements.Validator.class)
public @interface UniqueKeyElements {
    String message() default "com.inttra.mercury.bean.UniqueKeyElements";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<UniqueKeyElements, Object> {

        @Override
        public void initialize(UniqueKeyElements constraintAnnotation) {
            // added for backward compatibility
        }

        @Override
        public boolean isValid(Object value, ConstraintValidatorContext context) {
            if(value == null) {
                return false;
            }
            if (!(value instanceof UniqueElements)) {
                throw new IllegalCallerException("UniqueKeyElements annotation must be annotated classes with UniqueElements implementation");
            }
            return ((UniqueElements) value).isUnique();
        }
    }
}
