package com.example.autotest.handlers.addedservicehandlers;

import com.example.autotest.dto.AddedService;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.AddedServiceHandler;
import com.example.autotest.services.ApplicationConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.stereotype.Component;

import static com.example.autotest.util.WebElementUtil.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class TradeUpCartPageServiceHandler implements AddedServiceHandler {
    private static final String ADD_TRADE_UP_BTN = "//cx-cart-item-v2//div[@data-modelcode='%s']//app-cart-added-services-v2//button[@data-an-la='add service:trade-up' and @data-an-tr='shop-program-option']";
    private static final String DROPDOWN = "//div[@class='trade-up__wrapper' and .//li[contains(@data-an-la, 'trade-up:select device:') and contains(@data-an-la, '%s')]]//mat-expansion-panel-header[@role='button']";
    private static final String TYPE_ELEMENT = "//ul[@class='trade-up__dropdown-list']/li[contains(@data-an-la, 'trade-up:select device:') and contains(@data-an-la, '%s')]";
    private static final String FILLED_ELEMENT = "//span[@class='mat-content']/mat-panel-title[contains(text(), '%s')]";
    private static final String NEXT_MODAL_BTN = "//button[@data-an-la='trade-up:select device:next']";
    private static final String ADD_TO_CART_MODAL_BTN = "//button[@data-an-la='trade-up:apply discount:apply trade up']";
    private static final String CONSENT_CHECKBOX = "//div[contains(@class, 'modal__body')]//div[@class='mdc-checkbox' and //input[@type='checkbox']]";
    private static final String NEXT_BTN_DESKTOP = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and not(ancestor::app-sticky-cart-totals-v2)]";
    private static final String NEXT_BTN_MOBILE = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and ancestor::app-sticky-cart-totals-v2]";

    private final ApplicationConfigService applicationConfigServiceImpl;

    @Override
    public StepResult handleAddedService(final WebDriver webDriver, final CaseConfig caseConfig, final AddedService addedService) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        WebElement tradeUpBtn = waitClickable(webDriver, String.format(ADD_TRADE_UP_BTN, addedService.getEntrySku()));
        new Actions(webDriver).moveToElement(tradeUpBtn).perform();
        tradeUpBtn.click();
        waitForTime(2000L, caseConfig.getName());
        handleDropDown(addedService.getSize(), webDriver, caseConfig);
        handleDropDown(addedService.getBrand(), webDriver, caseConfig);
        clickBtn(webDriver, NEXT_MODAL_BTN);
        clickBtn(webDriver, CONSENT_CHECKBOX);
        clickBtn(webDriver, ADD_TO_CART_MODAL_BTN);
        doActionWithRetry(3, caseConfig, config -> {
            getNextStepButton(webDriver, caseConfig);
            return true;
        });
        stepResult.setSuccess(true);
        return stepResult;
    }

    private static void clickBtn(WebDriver webDriver, String path) {
        WebElement nextModal = waitClickable(webDriver, path);
        new Actions(webDriver).moveToElement(nextModal).perform();
        nextModal.click();
    }

    private void handleDropDown(String value, WebDriver webDriver, CaseConfig caseConfig) {
        String dropDownPath = String.format(DROPDOWN, value);
        String reference = String.format(FILLED_ELEMENT, value);
        WebElement filledReference = getElementIfAvailable(webDriver, reference, 1, caseConfig.getName());
        if (filledReference == null) {
            clickBtn(webDriver, dropDownPath);
            doActionWithRetry(3, caseConfig, config -> {
                final String sizePath = String.format(TYPE_ELEMENT, value);
                WebElement li = waitClickable(webDriver, sizePath);
                new Actions(webDriver).moveToElement(li).perform();
                li.click();
                return true;
            });
        }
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
