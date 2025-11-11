package com.example.autotest.handlers;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.example.autotest.dto.CaseConfig;

public interface DeliveryModeHandler {
    boolean handleDeliveryMode(WebDriver webDriver, CaseConfig caseConfig, WebElement element);
}
