package com.example.autotest.handlers;

import org.openqa.selenium.WebDriver;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;

public interface StepHandler {
    StepResult handleStep(WebDriver webDriver, CaseConfig caseConfig);
}
