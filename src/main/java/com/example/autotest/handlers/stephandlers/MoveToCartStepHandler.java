package com.example.autotest.handlers.stephandlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.StepHandler;

@Slf4j
@Component
@RequiredArgsConstructor
public class MoveToCartStepHandler implements StepHandler {
    @Value("${target.host}")
    private String host;
    private static final String CART_URL = "cart";
    
    @Override
    public StepResult handleStep(final WebDriver webDriver, final CaseConfig caseConfig) {
        StepResult result = new StepResult(this.getClass().getSimpleName(), caseConfig);
        String url = String.join("/", host, caseConfig.getLang(), CART_URL);
        if (StringUtils.isNotBlank(caseConfig.getMultistore())) {
            url = String.join("/", host, caseConfig.getLang(), "multistore/kzepp", caseConfig.getMultistore(), CART_URL);
        }
        webDriver.get(url);
        result.setSuccess(true);
        return result;
    }
}
