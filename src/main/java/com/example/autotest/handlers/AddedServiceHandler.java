package com.example.autotest.handlers;

import org.openqa.selenium.WebDriver;

import com.example.autotest.dto.AddedService;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;

public interface AddedServiceHandler {
    StepResult handleAddedService(WebDriver webDriver, CaseConfig caseConfig, AddedService addedService);
}
