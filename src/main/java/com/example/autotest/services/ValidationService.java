package com.example.autotest.services;

import org.openqa.selenium.WebDriver;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.Validation;

public interface ValidationService {

    boolean isValid(WebDriver webdriver, Validation validation, CaseConfig caseConfig);
}
