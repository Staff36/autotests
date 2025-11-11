package com.example.autotest.handlers.stephandlers;

import lombok.extern.slf4j.Slf4j;

import org.openqa.selenium.WebDriver;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.StepHandler;

@Component
@Slf4j
public class TestAlertCaseHandler implements StepHandler {
    @Override
    public StepResult handleStep(final WebDriver webDriver, final CaseConfig caseConfig) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        for (int i = 0; i < 20; i++) {
            log.info("[{}]: CASE FAILURE [{}]", caseConfig.getName(), i);
        }
        stepResult.setSuccess(false);
        return stepResult;

    }
}
