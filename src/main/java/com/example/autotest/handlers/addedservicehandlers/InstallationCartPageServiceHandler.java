package com.example.autotest.handlers.addedservicehandlers;

import static com.example.autotest.util.WebElementUtil.doActionWithRetry;
import static com.example.autotest.util.WebElementUtil.getElementIfAvailable;
import static com.example.autotest.util.WebElementUtil.waitClickable;
import static com.example.autotest.util.WebElementUtil.waitForTime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.AddedService;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CustomerInfo;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.AddedServiceHandler;
import com.example.autotest.services.ApplicationConfigService;

@Slf4j
@Component
@RequiredArgsConstructor
public class InstallationCartPageServiceHandler implements AddedServiceHandler {
    private static final String ADD_SAMSUNG_CARE_BTN = "//cx-cart-item-v2//div[@data-modelcode='%s']//app-cart-added-services-v2//button[@data-an-la='add service:free-installation' and @data-an-tr='shop-program-option']";
    private static final String CITY_LIST = "//div[@class='modal__body']//mat-select[@role='combobox']";
    private static final String CITY_SELECT = "//mat-option[.//span[contains(text(), '%s')]]";
    private static final String CONSENT_TEMPLATE = "//div[@class= 'mdc-checkbox' and .//input[@type='checkbox']]";
    private static final String ADD_TO_CART_BTN = "//div[@class='modal__footer']//button[@type='submit']";
    private static final String INSTALLATION_COST = "//div[.//div[contains(text(),  'Установка техники')] ]//div[@class='col-6 cx-summary-amount']";
    private static final String INSTALLATION_COST_KZ = "//div[.//div[contains(text(),  'Техниканы орнату')] ]//div[@class='col-6 cx-summary-amount']";
    private static final String INCLUDED = "Включена в стоимость";
    private static final String INCLUDED_KZ = "Құнына кіреді";
    private static final String NEXT_BTN_DESKTOP = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and not(ancestor::app-sticky-cart-totals-v2)]";
    private static final String NEXT_BTN_MOBILE = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and ancestor::app-sticky-cart-totals-v2]";

    private final ApplicationConfigService applicationConfigServiceImpl;
    
    @Override
    public StepResult handleAddedService(final WebDriver webDriver, final CaseConfig caseConfig, final AddedService addedService) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        WebElement instalationBtn = waitClickable(webDriver, String.format(ADD_SAMSUNG_CARE_BTN, addedService.getEntrySku()));
        new Actions(webDriver).moveToElement(instalationBtn).perform();
        instalationBtn.click();
        WebElement cityList = waitClickable(webDriver, CITY_LIST);
        new Actions(webDriver).moveToElement(cityList).perform();
        cityList.click();

        CustomerInfo customer = applicationConfigServiceImpl.getCustomer(caseConfig.getCustomerId());
        String city = customer.getCity().get(caseConfig.getLang());
        String citySelectPath = String.format(CITY_SELECT, city);
        waitForTime(2000, caseConfig.getName());

        WebElement citySelectedElement = waitClickable(webDriver, citySelectPath);
        new Actions(webDriver).moveToElement(citySelectedElement).perform();
        citySelectedElement.click();

        WebElement consentTemplate = waitClickable(webDriver, CONSENT_TEMPLATE);
        new Actions(webDriver).moveToElement(consentTemplate).perform();
        consentTemplate.click();

        WebElement addToCart = waitClickable(webDriver, ADD_TO_CART_BTN);
        new Actions(webDriver).moveToElement(addToCart).perform();
        addToCart.click();

        doActionWithRetry(3, caseConfig, config -> {
            WebElement nextStepButton = getNextStepButton(webDriver, caseConfig);
            new Actions(webDriver).moveToElement(nextStepButton).perform();
            return nextStepButton.isDisplayed();
        });
        String installationCostPath = "kz_kz".equalsIgnoreCase(caseConfig.getLang()) ? INSTALLATION_COST_KZ : INSTALLATION_COST;
        WebElement installationElement = getElementIfAvailable(webDriver, installationCostPath, 10, caseConfig.getName());
        if (Objects.nonNull(installationElement)) {
            String installationValue = installationElement.getText().trim();
            if (INCLUDED.equalsIgnoreCase(installationValue) || INCLUDED_KZ.equalsIgnoreCase(installationValue)) {
                log.info("[{}]: Installation added", caseConfig.getName());
                caseConfig.getValuesToValidate().put("installationAdded", "true");
                stepResult.setSuccess(true);
            } else {
                log.info("[{}]: Installation not added", caseConfig.getName());
                stepResult.setSuccess(false);
            }
        }
        return stepResult;
    }

    private WebElement getNextStepButton(final WebDriver webDriver, final CaseConfig caseConfig) {
        String nextBtn = "mobile".equalsIgnoreCase(caseConfig.getView()) ? NEXT_BTN_MOBILE : NEXT_BTN_DESKTOP;
        log.info("[{}]: Next BTN [{}]", caseConfig.getName(), nextBtn);
        try {
            return waitClickable(webDriver, nextBtn);
        } catch (NoSuchElementException e) {
            log.error("[{}]: Element {} not found, trying to find alternative version", caseConfig.getName(), nextBtn);
            nextBtn = NEXT_BTN_MOBILE.equals(nextBtn) ? NEXT_BTN_DESKTOP : NEXT_BTN_MOBILE;
            return waitClickable(webDriver, nextBtn);
        }
    }
}
