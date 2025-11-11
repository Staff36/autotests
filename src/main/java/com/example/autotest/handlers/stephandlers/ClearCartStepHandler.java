package com.example.autotest.handlers.stephandlers;

import static com.example.autotest.util.WebElementUtil.getElementIfAvailable;
import static com.example.autotest.util.WebElementUtil.waitClickable;
import static com.example.autotest.util.WebElementUtil.waitForTime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.StepHandler;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClearCartStepHandler implements StepHandler {
    @Value("${target.host}")
    private String host;
    private static final String CART_URL = "cart";
    private static final String CLEAR_CART = "//p[@data-an-tr='content-feature' and @data-an-la='product quantity banner:clear cart']";
    private static final String CART_EMPTY_LABEL = "//section[contains(@class, 'cart-details__empty')]";
    private static final String CONFIRM_REMOVING = "//button[@data-an-tr='cart-product-remove' and contains(@class, 'pill-btn--blue')]";

    @Override
    public StepResult handleStep(final WebDriver webDriver, final CaseConfig caseConfig) {
        if (!webDriver.getCurrentUrl().endsWith(CART_URL)) {
            String url =  String.join("/", host, caseConfig.getLang(), CART_URL);
            if (StringUtils.isNotBlank(caseConfig.getMultistore())) {
                url = String.join("/", host, caseConfig.getLang(), "multistore/kzepp", caseConfig.getMultistore(), CART_URL);
            }
            webDriver.get(url);
        }
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        WebElement elementIfAvailable = getElementIfAvailable(webDriver, CART_EMPTY_LABEL, 5, caseConfig.getName());
        for (int i = 0; i < 5; i++) {
            if (Objects.isNull(elementIfAvailable)) {
                clearCart(webDriver, caseConfig.getName());
            } else {
                break;
            }
            elementIfAvailable = getElementIfAvailable(webDriver, CART_EMPTY_LABEL, 10, caseConfig.getName());
        }

        stepResult.getValidationResultMap().put("SUCCESS", "Cart cleared");
        stepResult.setSuccess(true);
        return stepResult;
    }

    private static void clearCart(final WebDriver webDriver, String caseConfigName) {
        WebElement webElement = waitClickable(webDriver, CLEAR_CART);
        new Actions(webDriver).moveToElement(webElement).perform();
        webElement.click();
        WebElement confirm = waitClickable(webDriver, CONFIRM_REMOVING);
        waitForTime(1000, caseConfigName);
        new Actions(webDriver).moveToElement(confirm).perform();
        confirm.click();
    }

}
