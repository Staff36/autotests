package com.example.autotest.services.impl;

import static com.example.autotest.util.WebElementUtil.getElementIfAvailable;

import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.Operation;
import com.example.autotest.dto.Validation;
import com.example.autotest.services.ValidationService;

@Component
@Slf4j
public class ValidationServiceImpl implements ValidationService {
    private static final String PATTERN_NUMBERS = "[^0-9.-]";

    @Override
    public boolean isValid(final WebDriver webdriver, final Validation validation, final CaseConfig caseConfig) {
        log.info("[{}]: Validating [{}], operation [{}] expecting value [{}]", caseConfig.getName(), validation.getField(),  validation.getExpectedValue(), validation.getOperation());
        WebElement element = getElementIfAvailable(webdriver, validation.getField(), 10, caseConfig.getName());
        if (Objects.isNull(element)) {
            return validation.getOperation() == Operation.IS_NULL;
        } else if (validation.getOperation() == Operation.IS_NULL) {
            return false;
        }
        if (!NumberUtils.isCreatable(validation.getExpectedValue())) {
            log.info("[{}]: Expected value [{}] is not numeric", caseConfig.getName(), validation.getExpectedValue());
            boolean isEquals = validation.getExpectedValue().equalsIgnoreCase(element.getText().trim());
            return switch (validation.getOperation()) {
                case EQUALS -> isEquals;
                case NOT_EQUALS -> !isEquals;
                default -> false;
            };
        }

        int result;
        String value = StringUtils.defaultString(element.getText()).trim().replaceAll(PATTERN_NUMBERS, "");
        if (StringUtils.isNotBlank(value)) {
            log.info("[{}]: Expected value [{}] is numeric", caseConfig.getName(), validation.getExpectedValue());
            Double expectedDouble = NumberUtils.createDouble(validation.getExpectedValue());
            Double receivedDouble = NumberUtils.createDouble(value);
            result = receivedDouble.compareTo(expectedDouble);
        } else {
            log.warn("[{}]: Expected value [{}] is wrong", caseConfig.getName(), validation.getExpectedValue());
            return false;
        }
        return switch (validation.getOperation()) {
            case GREATER_THAN -> result > 0;
            case LESS_THAN -> result < 0;
            case EQUALS -> result == 0;
            default -> false;
        };

    }
}
