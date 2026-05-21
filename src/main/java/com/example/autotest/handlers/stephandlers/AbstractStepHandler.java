package com.example.autotest.handlers.stephandlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.WebDriver;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.ExecutionPoint;
import com.example.autotest.dto.StepResult;
import com.example.autotest.dto.Validation;
import com.example.autotest.handlers.StepHandler;
import com.example.autotest.services.ValidationService;

@Slf4j
@RequiredArgsConstructor
public abstract class AbstractStepHandler implements StepHandler {
    protected String stepName = this.getClass().getSimpleName().replace("StepHandler", StringUtils.EMPTY);
    private final ValidationService validationService;

    @Override
    public StepResult handleStep(final WebDriver webDriver, final CaseConfig caseConfig) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        stepResult.setSuccess(true);
        try {
            log.info("[{}]: enter step [{}]", caseConfig.getName(), this.getClass().getSimpleName());
            prepareStep(webDriver, caseConfig, stepResult);
            afterLoadValidation(webDriver, caseConfig, stepResult);
            handleStepInternal(webDriver, caseConfig, stepResult);
            beforeNextValidation(webDriver, caseConfig, stepResult);
            moveToNextStep(webDriver, caseConfig, stepResult);
        } catch (RuntimeException e) {
            log.error("[{}]: Caught exception: {}", caseConfig.getName(), e.getMessage(), e);
            stepResult.getValidationResultMap().put("Error", e.getMessage());
            stepResult.setSuccess(false);
        }
        log.info("[{}]: move out from step [{}]", caseConfig.getName(), this.getClass().getSimpleName());
        return stepResult;
    }

    protected abstract void handleStepInternal(final WebDriver webDriver, final CaseConfig caseConfig, StepResult stepResult)
            throws RuntimeException;

    protected void prepareStep(final WebDriver webDriver, final CaseConfig caseConfig, StepResult stepResult)
            throws RuntimeException {

    }

    protected void moveToNextStep(final WebDriver webDriver, final CaseConfig caseConfig, StepResult stepResult)
            throws RuntimeException {

    }

    protected void afterLoadValidation(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult) {
        handleValidations(webDriver, caseConfig, stepResult, ExecutionPoint.AFTER_LOAD);
    }

    protected void beforeNextValidation(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult) {
        handleValidations(webDriver, caseConfig, stepResult, ExecutionPoint.BEFORE_NEXT);
    }

    private void handleValidations(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult,
                                   ExecutionPoint executionPoint) {
        List<Validation> validations = CollectionUtils.emptyIfNull(caseConfig.getValidations()).stream()
                .filter(this::isValidationForCurrentStep)
                .toList();
        log.info("[{}]: validation on step [{}], executionPoint [{}], validationsCount:[{}]", caseConfig.getName(),
                this.getClass().getSimpleName(), executionPoint, validations.size());
        for (Validation validation : validations) {
            boolean valid = validationService.isValid(webDriver, validation, caseConfig);
            if (!valid) {
                stepResult.setSuccess(false);
            }
            stepResult.getValidationResultMap().put(validation.getField(), valid ? "SUCCESS" : "FAILURE");
        }
    }

    private boolean isValidationForCurrentStep(final Validation validation) {
        return StringUtils.equalsIgnoreCase(stepName, validation.getStep())
                || StringUtils.equalsIgnoreCase(getCaseStepName(), validation.getStep());
    }

    private String getCaseStepName() {
        return StringUtils.uncapitalize(StringUtils.removeEnd(stepName, "Page"));
    }
}


