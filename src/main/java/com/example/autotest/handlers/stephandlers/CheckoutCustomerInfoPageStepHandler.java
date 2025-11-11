package com.example.autotest.handlers.stephandlers;

import static com.example.autotest.util.JsUtil.waitForPageLoaded;
import static com.example.autotest.util.WebElementUtil.*;
import static com.example.autotest.util.WebElementUtil.doActionWithRetry;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CustomerInfo;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.StepHandler;
import com.example.autotest.services.ApplicationConfigService;
import com.example.autotest.services.ValidationService;

import java.util.Objects;

@Slf4j
@Component
public class CheckoutCustomerInfoPageStepHandler extends AbstractStepHandler {
    private static final String FIRST_NAME = "//input[@name='firstName']";
    private static final String LAST_NAME = "//input[@name='lastName']";
    private static final String PHONE = "//input[@name='phone']";
    private static final String TAX_NUMBER = "//input[@name='personalTaxNumber']";
    private static final String NEXT_BTN = "//button[@data-an-la='customer details:continue to delivery options']";
    public static final String STEP_URL_SUFFIX = "CHECKOUT_STEP_CONTACT_INFO";
    private static final String REGION_LIST = "//mat-select[@name='regionIso']";
    private static final String SELECTED_REGION = "//mat-option[.//span[text()='%s'] and @role='option']";
    private static final String FILLED_REGION = "//mat-select[@name='regionIso']//span[contains(@class, 'mat-mdc-select-min-line') and string-length(text()) > 0]";
    private static final String TOWN_LIST = "//mat-select[@name='town']";
    private static final String SELECTED_TOWN = "//mat-option[.//span[text()='%s'] and @role='option']";
    private static final String FILLED_TOWN = "//mat-select[@name='town']//span[contains(@class, 'mat-mdc-select-min-line') and string-length(text()) > 0]";
    private static final String STREET = "//input[@name='line1']";

    private final ApplicationConfigService applicationConfigService;

    public CheckoutCustomerInfoPageStepHandler(final ValidationService validationService,
            @Qualifier(value = "applicationConfigServiceImpl") final ApplicationConfigService applicationConfigService) {
        super(validationService);
        this.applicationConfigService = applicationConfigService;
    }

    @Override
    protected void handleStepInternal(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        waitForPageLoaded(webDriver, 5);
        if (caseConfig.isCustomerLoggedIn()) {
            waitForTime(7000, caseConfig.getName());
        }
        if (caseConfig.isCustomerLoggedIn() && !webDriver.getCurrentUrl().contains(STEP_URL_SUFFIX)) {
            log.info("[{}]: Customer logged in, SKIP STEP", caseConfig.getName());
            return;
        }
        final CustomerInfo customer = applicationConfigService.getCustomer(caseConfig.getCustomerId());
        fillElementIfEmpty(FIRST_NAME, customer.getName(), webDriver);
        fillElementIfEmpty(LAST_NAME, customer.getSurname(), webDriver);
        fillElementIfEmpty(PHONE, customer.getPhone(), webDriver);


        WebElement filledRegion = getElementIfAvailable(webDriver, FILLED_REGION, 1, caseConfig.getName());
        if (Objects.isNull(filledRegion)) {
            doActionWithRetry(3, caseConfig, (config) -> {
                WebElement regionList = waitClickable(webDriver, REGION_LIST);
                new Actions(webDriver).moveToElement(regionList).perform();
                regionList.click();
                return true;
            });
            doActionWithRetry(3, caseConfig, (config) -> {
                WebElement selectedRegion = waitClickable(webDriver,
                        String.format(SELECTED_REGION, customer.getRegion().get(caseConfig.getLang())));
                new Actions(webDriver).moveToElement(selectedRegion).perform();
                selectedRegion.click();
                return true;
            });

        }
        selectCity(webDriver, customer, caseConfig);
        fillElementIfEmpty(STREET, customer.getStreet(), webDriver);
        fillElementIfEmpty(TAX_NUMBER, customer.getTaxNumber(), webDriver);
        waitClickable(webDriver, NEXT_BTN);
    }

    private static void selectCity(final WebDriver webDriver, final CustomerInfo customer, CaseConfig caseConfig) {
        WebElement filledTown = getElementIfAvailable(webDriver, FILLED_TOWN, 1, caseConfig.getName());
        if (Objects.isNull(filledTown)) {
            for (int i = 0; i < 5; i++) {
                try {
                    WebElement townsList = waitClickable(webDriver, TOWN_LIST);
                    new Actions(webDriver).moveToElement(townsList).perform();
                    townsList.click();
                    WebElement selectedTown = waitClickable(webDriver, String.format(SELECTED_TOWN, customer.getCity().get(caseConfig.getLang())));
                    new Actions(webDriver).moveToElement(selectedTown).perform();
                    selectedTown.click();
                    break;
                } catch (RuntimeException e) {
                    log.warn("[{}]: FAILED to select city: {}, attempt {}", caseConfig.getName(), e.getMessage(), i + 1);
                    waitForTime(1000, caseConfig.getName());
                }
            }
        }

    }

    @Override
    protected void moveToNextStep(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        if (caseConfig.isCustomerLoggedIn() && !webDriver.getCurrentUrl().contains(STEP_URL_SUFFIX)) {
            return;
        }
        WebElement toDelivery = waitClickable(webDriver, NEXT_BTN);
        new Actions(webDriver).moveToElement(toDelivery).perform();
        toDelivery.click();
    }

    private void fillElementIfEmpty(String path, String value, WebDriver webDriver) {
        WebElement element = webDriver.findElement(By.xpath(path));
        String currentValue = element.getAttribute("value");
        if (StringUtils.isBlank(currentValue) ) {
            element.sendKeys(value);
        }
        element.click();
    } 
}
