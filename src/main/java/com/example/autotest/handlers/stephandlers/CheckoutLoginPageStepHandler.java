package com.example.autotest.handlers.stephandlers;

import static com.example.autotest.util.JsUtil.displayAlertAndWaitForCustomer;
import static com.example.autotest.util.JsUtil.waitForPageLoaded;
import static com.example.autotest.util.WebElementUtil.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.temporal.ChronoUnit;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CustomerInfo;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.StepHandler;
import com.example.autotest.services.ApplicationConfigService;

@Slf4j
@Component
@RequiredArgsConstructor
public class CheckoutLoginPageStepHandler implements StepHandler {
    public static final String ACCOUNT_SAMSUNG_COM_URL = "account.samsung.com";
    @Value("${target.host}")
    private String host;
    private static final String LOGIN_NEXT = "//button[@data-an-tr='account-login' and @data-an-la='samsung account']";
    private static final String GUEST_NEXT = "//button[@data-an-tr='account-login' and @data-an-la='guest']";
    private static final String NEXT_STEP_URL = "/checkout/one";
    private final ApplicationConfigService applicationConfigServiceImpl;

    @Override
    public StepResult handleStep(final WebDriver webDriver, final CaseConfig caseConfig) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        for (int i = 0; i < 5; i++) {
            if (!webDriver.getCurrentUrl().contains("cart")) {
                break;
            }
            waitForTime(2000, caseConfig.getName());    
        }
        waitForPageLoaded(webDriver, 7);
        waitForTime(2000, caseConfig.getName());
        if (!webDriver.getCurrentUrl().contains("guestlogin")) {
            log.info("[{}]: Customer logged in or already filled mail, SKIP STEP {}", caseConfig, this.getClass().getSimpleName());
            stepResult.setSuccess(true);
            return stepResult;
        }
        final CustomerInfo customer = applicationConfigServiceImpl.getCustomer(caseConfig.getCustomerId());
        if ("GUEST".equalsIgnoreCase(customer.getCustomerType())) {
            new WebDriverWait(webDriver, Duration.of(20, ChronoUnit.SECONDS)).until(ExpectedConditions.elementToBeClickable(By.id("mat-input-serverApp1")))
                    .sendKeys(customer.getEmail());

            boolean result = doActionWithRetry(5, caseConfig, config -> {
                WebElement nextBtn = waitClickable(webDriver, GUEST_NEXT);
                moveAndClick(webDriver, nextBtn);
                return true;
            });
            stepResult.setSuccess(result);
        } else {
            waitClickable(webDriver, LOGIN_NEXT).click();
            new WebDriverWait(webDriver, Duration.of(4, ChronoUnit.MINUTES)).until(ExpectedConditions.urlContains(ACCOUNT_SAMSUNG_COM_URL));
            boolean isCustomerCloseAlert = displayAlertAndWaitForCustomer(webDriver, "Требуется авторизация", 120, caseConfig.getName());
            if (!isCustomerCloseAlert) {
                stepResult.setSuccess(false);
                stepResult.getValidationResultMap().put("OPERATOR-ERROR", "Operator doesnt logged in customer");
                return stepResult;
            }
            new WebDriverWait(webDriver, Duration.of(4, ChronoUnit.MINUTES)).until(ExpectedConditions.urlContains(NEXT_STEP_URL));
            caseConfig.setCustomerLoggedIn(true);
            stepResult.setSuccess(true);
        }
        return stepResult;
    }
}
