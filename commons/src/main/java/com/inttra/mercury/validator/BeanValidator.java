package com.inttra.mercury.validator;

import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import javax.validation.Validation;
import javax.validation.ValidatorFactory;
import java.util.Set;

public class BeanValidator {

    private static final ValidatorFactory jsrValidatorFactory =
            Validation.buildDefaultValidatorFactory();

    private static final <T> Set<ConstraintViolation<T>> validate(T obj) {
       return jsrValidatorFactory.getValidator().validate(obj);
    }

    public static <T> void validateAndThrow(T obj) {
        Set<ConstraintViolation<T>> validationErrors = validate(obj);
        if(validationErrors != null && !validationErrors.isEmpty()) {
            throw new ConstraintViolationException(validationErrors);
        }
    }

    public static <T> void validateAndThrow(T obj, String nullObjectErrorMessage) {
        if (obj == null) {
            throw new RuntimeException(nullObjectErrorMessage);
        } else {
            validateAndThrow(obj);
        }
    }
}
