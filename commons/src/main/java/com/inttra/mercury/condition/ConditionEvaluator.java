package com.inttra.mercury.condition;

import com.google.common.base.Strings;
import lombok.extern.slf4j.Slf4j;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class ConditionEvaluator {

    // Condition Type _ Condition Value
    public static final String SOURCE_VALUES_KEY_FORMAT = "%s_%s";

    private static final String TARGET_TYPE_CONTEXT_CODE_NAME = "CONTEXT_CODE";


    /**
     *
     * @param conditionList
     * @param conditionOperator
     * @param sourceValueMap -> Map of values, Key for the map is TargetType_ValueType
     * @return
     */
    public static boolean evaluateConditions(List<Condition> conditionList, ConditionOperator conditionOperator, Map<String, Object> sourceValueMap) {
        return evaluateConditions(conditionList, conditionOperator, sourceValueMap, false);
    }

        /**
         * Evaluate Conditions,
         * @param conditionList
         * @param conditionOperator
         * @param sourceValueMap -> Map of values, Key for the map is TargetType_ValueType
         * @param mandateContextCode -> mandate if conextcode condition has to be provided.
         * @return
         */
    public static boolean evaluateConditions(List<Condition> conditionList, ConditionOperator conditionOperator, Map<String, Object> sourceValueMap, boolean mandateContextCode) {

        boolean subscriptionStatus = true;
        boolean contextStatus = false;

        /**
         * default context status, is used to define the context condition value when no context code is present.
         * mandateContextCodes == true -> it is mandatory to provide context code and context status is false if not present.
         * mandateContextCodes == false -> context code is optional and will evaluate if present, else the context status is true.
         */
        boolean default_ContextStatus = mandateContextCode ? false : true;

        // check for Contextcode.
        Optional<Condition> contextCodeCondition =  (conditionList == null || conditionList.isEmpty()) ? Optional.empty() : conditionList.stream()
                .filter(c -> c.getTargetType().name().equalsIgnoreCase(TARGET_TYPE_CONTEXT_CODE_NAME)).findFirst();

        contextStatus = contextCodeCondition.isPresent() ? evaluateCondition(contextCodeCondition.get(), sourceValueMap) : default_ContextStatus;
        log.debug(String.format("CONTEXT_CODE Status --> %s", contextStatus));

        if (contextStatus) {
            List<Condition> conditionsExceptContext = conditionList.stream().filter(c -> !c.getTargetType().name().equalsIgnoreCase(TARGET_TYPE_CONTEXT_CODE_NAME))
                    .collect(Collectors.toList());

            if (conditionsExceptContext != null && !conditionsExceptContext.isEmpty()) {
                Stream<Boolean> results = conditionsExceptContext.stream().map(condition -> evaluateCondition(condition, sourceValueMap));
                if (ConditionOperator.AND.equals(conditionOperator)) {
                    subscriptionStatus = results.reduce((statusX, statusY) -> statusX && statusY).orElse(false);
                } else if (ConditionOperator.OR.equals(conditionOperator)) {
                    subscriptionStatus = results.reduce((statusX, statusY) -> statusX || statusY).orElse(false);
                }

                log.debug(String.format("Condition Operator '%s' , Final SubscriptionStatus --> %s ", conditionOperator, subscriptionStatus));
            } else {
                // no conditions left.
                subscriptionStatus = true;
            }

        }

        return contextStatus && subscriptionStatus;

    }

    private static boolean evaluateCondition(Condition condition, Map<String, Object> sourceValue) {
        String keyName = String.format(SOURCE_VALUES_KEY_FORMAT, condition.getTargetType().name(), condition.getValueType().name());
        Object valueObj = sourceValue.getOrDefault(keyName, null);
        boolean result = false;
        if (valueObj != null) {
            if (valueObj instanceof String) {
                String valueStr = String.valueOf(valueObj);
                result = evaluateValue(valueStr, condition.getOperator(), condition.getValues());
            } else if (valueObj instanceof ArrayList) {
                List<String> valueArr = (ArrayList) valueObj;
                result = evaluateValueArray(valueArr, condition.getOperator(), condition.getValues());
            }
        }

        log.debug(String.format("Condition evaluation ; Source value %s ; TargetType %s ; Operator %s ; ValueType %s ; ConfiguredValues %s ; Result %s",
                sourceValue, condition.getTargetType(), condition.getOperator(), condition.getValueType(), String.join(",", condition.getValues()), result));

        return result;
    }

    private static boolean evaluateValueArray(List<String> sourceValueArray, Operator operator, List<String> configuredValues) {
        if (sourceValueArray == null && sourceValueArray.size() == 0) {
            return false;
        }
        List<String> sourceValueLowerArr = sourceValueArray.stream().map(String::toLowerCase).collect(Collectors.toList());
        List<String> configuredValuesToLower = configuredValues.stream().map(String::toLowerCase).collect(Collectors.toList());
        return sourceValueLowerArr.stream().anyMatch(sValue -> evaluateValue(sValue, operator, configuredValuesToLower));
    }

    private static boolean evaluateValue(String sourceValue, Operator operator, List<String> configuredValues) {
        if (Strings.isNullOrEmpty(sourceValue)) {
            return false;
        }

        // Evaluation is case insensitive
        String sourceValueLowerCase = sourceValue.toLowerCase();
        configuredValues = configuredValues.stream().map(val -> val.toLowerCase()).collect(Collectors.toList());

        switch (operator) {
            case EQ:
            case IN:
                return configuredValues.contains(sourceValueLowerCase);

            case CONTAINS:
                return configuredValues.stream().anyMatch(val -> sourceValueLowerCase.contains(val));

            case NOT_EQ:
            case NOT_IN:
                return !configuredValues.contains(sourceValueLowerCase);

            case STARTS_WITH:
                return configuredValues.stream().anyMatch(val -> sourceValueLowerCase.startsWith(val));

            default:
                return false;
        }
    }
}
