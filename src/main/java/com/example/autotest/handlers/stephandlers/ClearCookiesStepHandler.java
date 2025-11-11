package com.example.autotest.handlers.stephandlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.StepHandler;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClearCookiesStepHandler implements StepHandler {
    @Value("${target.host}")
    private String host;
    private static final String CART_URL = "/cart";

    @Override
    public StepResult handleStep(final WebDriver webDriver, final CaseConfig caseConfig) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        if (Boolean.parseBoolean(caseConfig.getClearCookies())) {
            if (!webDriver.getCurrentUrl().contains(host)) {
                webDriver.get(String.join("/", host, caseConfig.getLang(), CART_URL));
            }
            webDriver.manage().deleteAllCookies();
        }
        stepResult.setSuccess(true);
        return stepResult;
    }
}
