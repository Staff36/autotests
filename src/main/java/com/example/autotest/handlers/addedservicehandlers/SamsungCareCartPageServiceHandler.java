package com.example.autotest.handlers.addedservicehandlers;

import static com.example.autotest.util.WebElementUtil.getElementIfAvailable;
import static com.example.autotest.util.WebElementUtil.waitClickable;

import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.AddedService;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.AddedServiceHandler;

@Slf4j
@Component
public class SamsungCareCartPageServiceHandler implements AddedServiceHandler {
    private static final String ADD_SAMSUNG_CARE_BTN = "//cx-cart-item-v2//div[@data-modelcode='%s']//app-cart-added-services-v2//button[@data-an-la='add service:samsung care' and @data-an-tr='shop-program-option']";
    private static final String CONSENT_TEMPLATE = "//div[@class= 'mdc-checkbox' and .//input[@type='checkbox']]";
    private static final String ADD_TO_CART_BTN = "//button[@data-an-la='samsung care:confirm' and @data-an-tr='add-to-cart']";
    private static final String SC_COST = "//div[.//div[contains(text(),  'Сертификат')] and @class = 'cx-summary-row ng-star-inserted']//div[@class='col-4 cx-summary-amount']";
    private static final String NEXT_BTN_DESKTOP = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and not(ancestor::app-sticky-cart-totals-v2)]";
    private static final String NEXT_BTN_MOBILE = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and ancestor::app-sticky-cart-totals-v2]";
    private static final String PATTERN_NUMBERS = "[^0-9.-]";

    @Override
    public StepResult handleAddedService(final WebDriver webDriver, final CaseConfig caseConfig, final AddedService addedService) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        WebElement samsungCareBtn = waitClickable(webDriver, String.format(ADD_SAMSUNG_CARE_BTN, addedService.getEntrySku()));
        new Actions(webDriver).moveToElement(samsungCareBtn).perform();
        samsungCareBtn.click();
        WebElement consentTemplate = waitClickable(webDriver, CONSENT_TEMPLATE);
        new Actions(webDriver).moveToElement(consentTemplate).perform();
        consentTemplate.click();
        WebElement addToCart = waitClickable(webDriver, ADD_TO_CART_BTN);
        new Actions(webDriver).moveToElement(addToCart).perform();
        addToCart.click();
        getNextStepButton(webDriver, caseConfig);
        stepResult.getValidationResultMap().put(addedService.getType(), "Successfully added");
        WebElement scDiscount = getElementIfAvailable(webDriver, SC_COST, 5, caseConfig.getName());
        if (Objects.nonNull(scDiscount)) {
            String scPrice = scDiscount.getText().replaceAll(PATTERN_NUMBERS, "");
            caseConfig.getValuesToValidate().put("samsungCarePrice", scPrice);
        }
        log.info("[{}]: Samsung care added", caseConfig.getName());
        stepResult.setSuccess(true);
        return stepResult;
    }

    private static WebElement getNextStepButton(final WebDriver webDriver, final CaseConfig caseConfig) {
        WebElement nextStep;
        String nextBtn = "mobile".equalsIgnoreCase(caseConfig.getView()) ? NEXT_BTN_MOBILE : NEXT_BTN_DESKTOP;
        log.info("[{}]: Next BTN [{}]", caseConfig.getName(), nextBtn);
        try {
            nextStep = waitClickable(webDriver, nextBtn);
        } catch (NoSuchElementException e) {
            log.error("[{}]: Element {} not found, trying to find alternative version", caseConfig.getName(), nextBtn);
            nextBtn = NEXT_BTN_MOBILE.equals(nextBtn) ? NEXT_BTN_DESKTOP : NEXT_BTN_MOBILE;
            nextStep = waitClickable(webDriver, nextBtn);
        }
        return nextStep;
    }
}
