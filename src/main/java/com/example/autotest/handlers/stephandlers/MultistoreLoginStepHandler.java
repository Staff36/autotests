package com.example.autotest.handlers.stephandlers;

import static com.example.autotest.util.JsUtil.displayAlertAndWaitForCustomer;
import static com.example.autotest.util.JsUtil.waitForPageLoaded;
import static com.example.autotest.util.WebElementUtil.getElementIfAvailable;
import static com.example.autotest.util.WebElementUtil.waitClickable;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.StepHandler;

@Component
public class MultistoreLoginStepHandler implements StepHandler {
    @Value("${target.host}")
    private String host;
    private static final String ACCOUNT_SAMSUNG_COM_URL = "account.samsung.com";
    private static final String CONSENT = "//div[@mat-internal-form-field and .//input[@type='checkbox']]";
    private static final String CONSENT_SELECTED = "//div[@mat-internal-form-field]//input[@type='checkbox' and contains(@class, 'mdc-checkbox--selected')]";
    private static final String LOGIN_BTN = "//button[@data-an-tr='account-login' and @data-an-la='samsung account']";
    @Override
    public StepResult handleStep(final WebDriver webDriver, final CaseConfig caseConfig) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        stepResult.setSuccess(true);
        String url = host + "/" + caseConfig.getLang() + "/multistore/kzepp/" + caseConfig.getMultistore();
        webDriver.get(url);
        waitForPageLoaded(webDriver, 10);
        if (!webDriver.getCurrentUrl().contains("/auth/multistore")) {
            return stepResult;
        }
        WebElement consent = waitClickable(webDriver, CONSENT);
        WebElement selectedTemplate = getElementIfAvailable(webDriver, CONSENT_SELECTED, 4, caseConfig.getName());
        if (Objects.isNull(selectedTemplate)) {
            new Actions(webDriver).moveToElement(consent).perform();
            consent.click();
        }
        WebElement loginBtn = waitClickable(webDriver, LOGIN_BTN);
        new Actions(webDriver).moveToElement(consent).perform();
        loginBtn.click();
        new WebDriverWait(webDriver, Duration.of(4, ChronoUnit.MINUTES)).until(ExpectedConditions.urlContains(ACCOUNT_SAMSUNG_COM_URL));
        boolean isCustomerCloseAlert = displayAlertAndWaitForCustomer(webDriver, "Требуется авторизация", 120, caseConfig.getName());
        if (!isCustomerCloseAlert) {
            stepResult.setSuccess(false);
            stepResult.getValidationResultMap().put("OPERATOR-ERROR", "Operator doesnt logged in customer");
            return stepResult;
        }
        new WebDriverWait(webDriver, Duration.of(4, ChronoUnit.MINUTES)).until(ExpectedConditions.urlContains("multistore/" + caseConfig.getMultistore()));
        boolean isSamsungUrl = webDriver.getCurrentUrl().endsWith("multistore/" + caseConfig.getMultistore() + "/");
        if (isSamsungUrl) {
            caseConfig.setCustomerLoggedIn(true);
        } else {
            stepResult.setSuccess(false);
        }
        return stepResult;
    }
}
