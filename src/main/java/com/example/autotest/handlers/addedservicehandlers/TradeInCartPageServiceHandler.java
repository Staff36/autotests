package com.example.autotest.handlers.addedservicehandlers;

import static com.example.autotest.util.JsUtil.openNewTab;
import static com.example.autotest.util.JsUtil.waitForPageLoaded;
import static com.example.autotest.util.WebElementUtil.*;

import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.net.URL;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.AddedService;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CaseExecutionDto;
import com.example.autotest.dto.CustomerInfo;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.AddedServiceHandler;
import com.example.autotest.services.ApplicationConfigService;
import com.example.autotest.telegram.TelegramBot;

@Slf4j
@Component
public class TradeInCartPageServiceHandler implements AddedServiceHandler {
    private static final String ADD_TRADE_IN_BTN = "//cx-cart-item-v2//div[@data-modelcode='%s']//app-cart-added-services-v2//button[@data-an-la='add service:trade-in' and @data-an-tr='shop-program-option']";
    private static final String LINK = "//div[@class='steps-container__qr']/div/div/a";
    private static final String PHONE_LINK = "//input[@id='phoneInput']";
    private static final String START_TRADEIN = "//button[@id='startButton']";
    private static final String SMARTPHONE = "//div[@data-id='smartphone']";
    private static final String SELECT_ITEM = "//div[@data-value='%s' and @role='option']";
    private static final String CONFITM_MODEL = "//button[@id='button-start']";
    private static final String WORK_STATE_BTN = "//button[@data-select-condition='work']";
    private static final String CONFIRM_NORMAL_STATE = "//button[@id='confirmNormalState']";
    private static final String TO_PHOTO_BTN = "//button[@id='next']";
    private static final String INPUT_FILE = "//input[@type='file' and contains(@class, 'photo-input-library') and contains(@accept, '.jpeg')]";
    private static final String TO_RESULT = "//button[@id='nextScreenButton']";
    private static final String ADD_TO_CART_BUTTON = "//button[@data-an-la='trade-in:apply discount:add to cart' and @data-modelname='TRADE-IN']";
    private static final String NEXT_BTN_DESKTOP = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and not(ancestor::app-sticky-cart-totals-v2)]";
    private static final String NEXT_BTN_MOBILE = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and ancestor::app-sticky-cart-totals-v2]";
    private static final String TRADE_IN_DISCOUNT = "//div[.//div[text() = ' Сумма '] and @class = 'cx-summary-row ng-star-inserted']//div[@class='col-4 cx-summary-amount']";
    private static final String PATTERN_NUMBERS = "[^0-9.-]";
    @Autowired
    private ApplicationConfigService applicationConfigServiceImpl;
    @Autowired
    private SimpMessagingTemplate template;
    // @Autowired
    // private TelegramBot telegramBot;
    
    @Override
    public StepResult handleAddedService(final WebDriver webDriver, final CaseConfig caseConfig, final AddedService addedService) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        WebElement addTradeInBtn = waitClickable(webDriver, String.format(ADD_TRADE_IN_BTN, addedService.getEntrySku()));
        moveAndClick(webDriver, addTradeInBtn);
        waitForTime(1000, caseConfig.getName());
        template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "TradeIn- handling popup"));
        ExpectedCondition<Boolean> href = ExpectedConditions.attributeContains(By.xpath(LINK), "href", "https://ts3.tki.ltd/");
        new WebDriverWait(webDriver, Duration.of(10, ChronoUnit.SECONDS)).until(href);
        WebElement link = waitClickable(webDriver, LINK);
        String tradeInRef = link.getAttribute("href");

        boolean isLinkSuccessfull = false;
        for (int i = 0; i < 5; i++) {
            try {
                moveAndClick(webDriver, link);
                isLinkSuccessfull = true;
                break;
            } catch (ElementClickInterceptedException e) {
                log.warn("[{}]: {}", caseConfig.getName(), e.getMessage());
                waitForTime(1000, caseConfig.getName());
            }
        }
        if (!isLinkSuccessfull) {
            log.warn("[{}]: Opening link {} manually", caseConfig.getName(), tradeInRef);
            openNewTab(webDriver,  tradeInRef, false);
        }
        waitForTime(1000, caseConfig.getName());
        List<String> tabs = new ArrayList<>(webDriver.getWindowHandles());
        webDriver.switchTo().window(tabs.get(tabs.size() - 1));
        template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "On telekom site"));
        try {
            waitForPageLoaded(webDriver, 12);
        } catch (TimeoutException e) {
            log.error("[{}]: {}", caseConfig.getName(), e.getMessage(), e);
        }
        final CustomerInfo customer = applicationConfigServiceImpl.getCustomer(caseConfig.getCustomerId());
        waitClickable(webDriver, PHONE_LINK).sendKeys("7" + customer.getPhone());
        waitClickable(webDriver, START_TRADEIN).click();
        template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "TradeIn- Selecting device"));
        waitClickable(webDriver, SMARTPHONE).click();
        waitClickable(webDriver, String.format(SELECT_ITEM, addedService.getBrand())).click();
        selectItem(webDriver, addedService.getServiceSku());
        selectItem(webDriver, addedService.getMemory());
        waitClickable(webDriver, CONFITM_MODEL).click();
        
        // 

        moveAndClick(webDriver, waitClickable(webDriver, WORK_STATE_BTN));
        moveAndClick(webDriver, waitClickable(webDriver, CONFIRM_NORMAL_STATE));

        waitClickable(webDriver, TO_PHOTO_BTN).click();
        List<WebElement> elements = webDriver.findElements(By.xpath(INPUT_FILE));
        template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "TradeIn- Uploading Photo"));
        URL resource = this.getClass().getClassLoader().getResource("tradein-grade-c.png");
        File uploadFile = new File(resource.getPath());
        for(WebElement uploadElement : elements) {
            uploadElement.sendKeys(uploadFile.getAbsolutePath());
        }
        waitClickable(webDriver, TO_RESULT).click();
        webDriver.close();
        webDriver.switchTo().window(tabs.get(0));
        try {
            final Cookie cookieNamed = webDriver.manage().getCookieNamed("kz-cart");
            // telegramBot.sendAskToEvaluateTKI(cookieNamed.getValue(), String.join(" ",addedService.getBrand(), addedService.getServiceSku()));
        } catch (RuntimeException e) {
            log.error("[{}]: {}", caseConfig.getName(), e.getMessage());
        }
        CaseExecutionDto caseExecutionDto = new CaseExecutionDto(caseConfig.getName(), "TradeIn evaluation");
        caseExecutionDto.setLink(link.getAttribute("href"));
        template.convertAndSend("/topic/execution", caseExecutionDto);
        waitClickable(webDriver, ADD_TO_CART_BUTTON, 600).click();
        WebElement nextStepButton = getNextStepButton(webDriver, caseConfig);
        for (int i = 0; i < 20; i++) {
            if (nextStepButton.isDisplayed()) {
                break;
            } 
            waitForTime(500, caseConfig.getName());
        }
        WebElement tradeInDiscount = getElementIfAvailable(webDriver, TRADE_IN_DISCOUNT, 5, caseConfig.getName());
        if (Objects.nonNull(tradeInDiscount)) {
            String discount = tradeInDiscount.getText().replaceAll(PATTERN_NUMBERS, "");
            stepResult.getValidationResultMap().put("TRADE_IN DISCOUNT", discount);
            caseConfig.getValuesToValidate().put("tradeInDiscount", discount);
        }
        log.info("[{}]: TradeIn added", caseConfig.getName());
        template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "TradeIn- Added"));
        stepResult.setSuccess(true);
       return stepResult;
    }

    private void selectItem(WebDriver webDriver, String value) {
        WebElement element = waitClickable(webDriver, String.format(SELECT_ITEM, value));
        new Actions(webDriver).moveToElement(element).click().perform();
    }

    private static WebElement getNextStepButton(final WebDriver webDriver, final CaseConfig caseConfig) {
        WebElement nextStep;
        String nextBtn = "mobile".equalsIgnoreCase(caseConfig.getView()) ? NEXT_BTN_MOBILE : NEXT_BTN_DESKTOP;
        log.info("[{}]: Next BTN [{}]",caseConfig.getName(), nextBtn);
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
